package com.example.data.ai

import android.content.Context
import android.util.Log
import com.example.data.local.SecureKeyManager
import com.example.data.local.SettingsDataStore
import com.example.data.model.ControlMode
import com.example.data.model.GameSite
import com.example.data.model.OfflineGame
import com.example.ui.player.isNetworkAvailable
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

private const val TAG = "GeminiAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
const val DEFAULT_GEMINI_REST_MODEL = "gemini-3.5-flash-lite"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed class AiResult<out T> {
    data class Success<T>(val data: T) : AiResult<T>()
    data class Error(val messageAr: String, val messageEn: String) : AiResult<Nothing>()
}

data class AiControlSuggestion(
    val explanation: String,
    val recommendedMode: ControlMode,
    val actionSummary: String
)

class GeminiAiService(
    private val context: Context,
    private val secureKeyManager: SecureKeyManager,
    private val settingsStore: SettingsDataStore? = null
) {
    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    // Flagship efficiency model for keyless Firebase AI Logic mode.
    private val primaryModel: GenerativeModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    // Ultra-fast automatic fallback model for Firebase AI Logic mode.
    private val fallbackModel: GenerativeModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun recommendGames(
        prompt: String,
        sites: List<GameSite>,
        offlineGames: List<OfflineGame>,
        isArabic: Boolean,
        onPartialText: (String) -> Unit = {}
    ): AiResult<String> {
        val siteNames = sites.take(25).joinToString(", ") { "${it.name} (${it.category.arabicLabel})" }
        val offlineNames = offlineGames.joinToString(", ") { it.titleAr }
        val systemPrompt = if (isArabic) {
            """
            أنت مساعد ألعاب ذكي داخل تطبيق GameVerse.
            المواقع المتاحة: $siteNames
            الألعاب الأوفلاين المتاحة: $offlineNames
            اقترح 3 إلى 5 ألعاب أو مواقع مناسبة لطلب المستخدم التالي مع ذكر سبب الاختيار وإذا كانت تعمل أوفلاين أو أونلاين، بشكل مختصر وواضح بالعربية:
            طلب المستخدم: $prompt
            """.trimIndent()
        } else {
            """
            You are a smart gaming assistant inside GameVerse.
            Available sites: $siteNames
            Available offline games: $offlineNames
            Recommend 3-5 matching games or sites for the user's request concisely:
            Request: $prompt
            """.trimIndent()
        }
        return generateText(systemPrompt, onPartialText)
    }

    suspend fun explainControlsAndSuggestPreset(
        gameTitle: String,
        gameUrlOrType: String,
        isArabic: Boolean,
        onPartialText: (String) -> Unit = {}
    ): AiResult<AiControlSuggestion> {
        val prompt = if (isArabic) {
            """
            اشرح بإيجاز طريقة اللعب والأزرار المناسبة للعبة "$gameTitle" ($gameUrlOrType).
            ثم في السطر الأخير أضف EXACTLY أحد الوسمين فقط:
            [PRESET:PC] إذا كانت اللعبة تعتمد على الكيبورد والماوس (مثل ألعاب التصويب FPS، الكمبيوتر، IGI، DOS)
            أو [PRESET:CONSOLE] إذا كانت لعبة كونسول أو آركيد أو منصة (A B X Y + اتجاهات).
            """.trimIndent()
        } else {
            """
            Briefly explain how to play "$gameTitle" ($gameUrlOrType) and its best controls.
            On the very last line include ONLY one tag:
            [PRESET:PC] for keyboard/mouse PC/FPS games, or [PRESET:CONSOLE] for console/arcade D-pad + ABXY games.
            """.trimIndent()
        }
        return when (val res = generateText(prompt) { partial ->
            onPartialText(stripPresetTags(partial))
        }) {
            is AiResult.Error -> res
            is AiResult.Success -> {
                val raw = res.data
                val isPc = raw.contains("[PRESET:PC]", ignoreCase = true)
                val clean = stripPresetTags(raw)
                val summary = if (isPc) {
                    if (isArabic) "نمط كمبيوتر (WASD + كاميرا + تصويب)" else "PC Mode (WASD + Mouse Look)"
                } else {
                    if (isArabic) "نمط كونسول (أسهم + A B X Y + L/R)" else "Console Mode (D-Pad + ABXY + L/R)"
                }
                AiResult.Success(
                    AiControlSuggestion(
                        explanation = clean,
                        recommendedMode = if (isPc) ControlMode.PC else ControlMode.CONSOLE,
                        actionSummary = summary
                    )
                )
            }
        }
    }

    suspend fun translatePageTextToArabic(
        pageSnippet: String,
        onPartialText: (String) -> Unit = {}
    ): AiResult<String> {
        val clipped = pageSnippet.take(3500)
        if (clipped.isBlank()) {
            return AiResult.Error(
                "لا يوجد نص ظاهر في الصفحة للترجمة",
                "No visible text found on page to translate"
            )
        }
        val prompt = """
            ترجم نصوص واجهة هذه اللعبة/الصفحة إلى العربية الفصحى البسيطة بشكل مرتب ومختصر مع شرح الأزرار أو التعليمات المهمة فقط:
            $clipped
        """.trimIndent()
        return generateText(prompt, onPartialText)
    }

    suspend fun troubleshootPlayback(
        issueDescription: String,
        contextInfo: String,
        isArabic: Boolean,
        onPartialText: (String) -> Unit = {}
    ): AiResult<String> {
        val prompt = if (isArabic) {
            """
            المستخدم يواجه مشكلة تشغيل في تطبيق ألعاب WebView/محاكي على أندرويد.
            معلومات السياق: $contextInfo
            وصف المشكلة: $issueDescription
            أعطِ خطوات عملية ومحددة داخل التطبيق لحل المشكلة (مثل تفعيل وضع سطح المكتب، تبديل الجودة إلى متوازنة، تفعيل الصوت، أو مسح الكاش، أو فتح في Chrome Custom Tabs) بإيجاز شديد بالعربية.
            """.trimIndent()
        } else {
            """
            A user has a playback issue in an Android WebView/emulator gaming app.
            Context: $contextInfo
            Issue: $issueDescription
            Give concise actionable steps using app settings (Desktop mode, quality, sound, cache clear, Chrome Custom Tabs).
            """.trimIndent()
        }
        return generateText(prompt, onPartialText)
    }

    suspend fun smartSearch(
        query: String,
        sites: List<GameSite>,
        offlineGames: List<OfflineGame>,
        isArabic: Boolean,
        onPartialText: (String) -> Unit = {}
    ): AiResult<String> {
        val catalog = buildString {
            sites.forEach { append("- موقع: ${it.name} | قسم: ${it.category.arabicLabel} | رابط: ${it.url}\n") }
            offlineGames.forEach { append("- أوفلاين: ${it.titleAr} (${it.type.arabicLabel})\n") }
        }
        val prompt = if (isArabic) {
            """
            ابحث بذكاء في القائمة التالية عن أفضل التطابقات لطلب المستخدم "$query" واذكر الأسماء الدقيقة من القائمة فقط مع وصف سطر واحد لكل نتيجة:
            $catalog
            """.trimIndent()
        } else {
            """
            Smart search the following catalog for "$query" and return the best matching exact names with a 1-line description:
            $catalog
            """.trimIndent()
        }
        return generateText(prompt, onPartialText)
    }

    /**
     * Tests either the provided key override (e.g. currently typed in Settings) or the saved encrypted key
     * against the configured REST model using a minimal prompt. Never logs the API key.
     */
    suspend fun testApiKey(
        rawKeyOverride: String? = null,
        modelOverride: String? = null
    ): AiResult<String> {
        val keyToTest = rawKeyOverride?.trim()?.takeIf { it.isNotEmpty() }
            ?: secureKeyManager.getDecryptedGeminiApiKey()?.trim()

        if (keyToTest.isNullOrBlank()) {
            return AiResult.Error(
                messageAr = "أدخل مفتاح Gemini API أولاً لاختباره.",
                messageEn = "Enter a Gemini API key first to test."
            )
        }
        if (!context.isNetworkAvailable()) {
            return AiResult.Error(
                messageAr = "لا يوجد اتصال بالإنترنت.",
                messageEn = "No internet connection."
            )
        }

        val targetModel = sanitizeModelName(
            modelOverride ?: settingsStore?.getCurrent()?.geminiRestModel ?: DEFAULT_GEMINI_REST_MODEL
        )
        return when (val res = callOfficialRestApi(
            apiKey = keyToTest,
            modelName = targetModel,
            prompt = "Reply with OK.",
            maxOutputTokens = 16
        )) {
            is AiResult.Success -> AiResult.Success(targetModel)
            is AiResult.Error -> res
        }
    }

    private fun stripPresetTags(text: String): String =
        text.replace("[PRESET:PC]", "", ignoreCase = true)
            .replace("[PRESET:CONSOLE]", "", ignoreCase = true)
            .trim()

    fun sanitizeModelName(raw: String?): String {
        val cleaned = raw.orEmpty()
            .trim()
            .removePrefix("models/")
            .replace(Regex("[^a-zA-Z0-9._-]"), "")
        return cleaned.ifBlank { DEFAULT_GEMINI_REST_MODEL }
    }

    private suspend fun generateText(
        prompt: String,
        onPartialText: (String) -> Unit = {}
    ): AiResult<String> {
        if (!context.isNetworkAvailable()) {
            return AiResult.Error(
                messageAr = "لا يوجد اتصال بالإنترنت لاستخدام مساعد الذكاء الاصطناعي حالياً.",
                messageEn = "No internet connection available for AI assistant."
            )
        }

        // Route 1: If user saved an encrypted Gemini API key in Settings, use the official Gemini REST API directly.
        val userApiKey = secureKeyManager.getDecryptedGeminiApiKey()?.trim()
        if (!userApiKey.isNullOrBlank()) {
            val modelName = sanitizeModelName(
                settingsStore?.getCurrent()?.geminiRestModel ?: DEFAULT_GEMINI_REST_MODEL
            )
            val restResult = callOfficialRestApi(
                apiKey = userApiKey,
                modelName = modelName,
                prompt = prompt
            )
            if (restResult is AiResult.Success) {
                onPartialText(restResult.data)
            }
            return restResult
        }

        // Route 2: Default fallback to Firebase AI Logic when no user API key is configured.
        return streamWithFirebaseAiLogic(prompt, onPartialText)
    }

    private suspend fun callOfficialRestApi(
        apiKey: String,
        modelName: String,
        prompt: String,
        maxOutputTokens: Int? = null
    ): AiResult<String> = withContext(Dispatchers.IO) {
        val safeModel = sanitizeModelName(modelName)
        var conn: HttpURLConnection? = null
        try {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent"
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                // Pass API key via header so it never appears in URLs or logs.
                setRequestProperty("x-goog-api-key", apiKey)
            }

            val bodyJson = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", prompt))
                        )
                    )
                )
                if (maxOutputTokens != null) {
                    put("generationConfig", JSONObject().put("maxOutputTokens", maxOutputTokens))
                }
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(bodyJson.toString())
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                return@withContext mapRestHttpError(code, responseText, safeModel)
            }

            val root = JSONObject(responseText)
            val text = root.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                ?.trim()

            if (text.isNullOrBlank()) {
                AiResult.Error(
                    messageAr = "لم يتم استلام رد من Gemini، حاول مرة أخرى.",
                    messageEn = "Empty response from Gemini, please try again."
                )
            } else {
                AiResult.Success(text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: UnknownHostException) {
            AiResult.Error(
                messageAr = "لا يوجد اتصال بالإنترنت أو تعذر الوصول لخادم Gemini.",
                messageEn = "No internet connection or unable to reach Gemini server."
            )
        } catch (_: SocketTimeoutException) {
            AiResult.Error(
                messageAr = "انتهت مهلة الاتصال بخادم Gemini. حاول مرة أخرى.",
                messageEn = "Connection to Gemini timed out. Please try again."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Gemini REST API request failed (${e.javaClass.simpleName})")
            AiResult.Error(
                messageAr = "تعذر الاتصال بـ Gemini API: ${e.javaClass.simpleName}",
                messageEn = "Gemini REST API error: ${e.javaClass.simpleName}"
            )
        } finally {
            conn?.disconnect()
        }
    }

    private fun mapRestHttpError(code: Int, responseText: String, modelName: String): AiResult.Error {
        val rawMsg = runCatching {
            JSONObject(responseText).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
        val lower = rawMsg.lowercase()

        return when {
            code == 401 ||
                code == 403 ||
                "api key not valid" in lower ||
                "api_key_invalid" in lower ||
                "permission_denied" in lower -> {
                AiResult.Error(
                    messageAr = "مفتاح خاطئ أو غير مصرح به (HTTP $code).",
                    messageEn = "Invalid or unauthorized API key (HTTP $code)."
                )
            }
            code == 429 ||
                "quota" in lower ||
                "resource_exhausted" in lower ||
                "rate limit" in lower -> {
                AiResult.Error(
                    messageAr = "تم تجاوز الحصة المسموح بها للمفتاح (Quota Exceeded).",
                    messageEn = "API quota exceeded (HTTP $code)."
                )
            }
            code == 404 || "not found" in lower || "is not supported" in lower -> {
                AiResult.Error(
                    messageAr = "النموذج ($modelName) غير متاح لهذا المفتاح. غيّر اسم النموذج من الإعدادات.",
                    messageEn = "Model ($modelName) is unavailable for this key."
                )
            }
            else -> {
                val safeDetail = rawMsg.take(120).ifBlank { "HTTP $code" }
                AiResult.Error(
                    messageAr = "فشل طلب Gemini API ($safeDetail).",
                    messageEn = "Gemini API error ($safeDetail)."
                )
            }
        }
    }

    private suspend fun streamWithFirebaseAiLogic(
        prompt: String,
        onPartialText: (String) -> Unit
    ): AiResult<String> {
        return try {
            val fullText = runWithFallback { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onPartialText(accumulated.toString())
                    }
                }
                accumulated.toString().trim()
            }

            if (fullText.isBlank()) {
                AiResult.Error(
                    messageAr = "لم يتم استلام رد من المساعد، حاول مرة أخرى.",
                    messageEn = "Empty response from Gemini, please try again."
                )
            } else {
                AiResult.Success(fullText)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini streaming timed out after fallback attempt", e)
            AiResult.Error(
                messageAr = "انتهت مهلة الاتصال بالذكاء الاصطناعي. حاول مرة أخرى.",
                messageEn = "Gemini request timed out. Please try again."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI Logic generation failed", e)
            val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Unknown error"
            AiResult.Error(
                messageAr = "تعذر الاتصال بـ Gemini عبر Firebase AI Logic: $detail",
                messageEn = "Firebase AI Logic error: $detail"
            )
        }
    }
}
