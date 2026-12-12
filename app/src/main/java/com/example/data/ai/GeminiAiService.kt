package com.example.data.ai

import android.content.Context
import com.example.data.local.SecureKeyManager
import com.example.data.model.ControlMode
import com.example.data.model.GameSite
import com.example.data.model.OfflineGame
import com.example.ui.player.isNetworkAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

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
    private val secureKeyManager: SecureKeyManager
) {
    private val endpointBase =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"

    suspend fun recommendGames(
        prompt: String,
        sites: List<GameSite>,
        offlineGames: List<OfflineGame>,
        isArabic: Boolean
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
        return generateText(systemPrompt)
    }

    suspend fun explainControlsAndSuggestPreset(
        gameTitle: String,
        gameUrlOrType: String,
        isArabic: Boolean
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
        return when (val res = generateText(prompt)) {
            is AiResult.Error -> res
            is AiResult.Success -> {
                val raw = res.data
                val isPc = raw.contains("[PRESET:PC]", ignoreCase = true)
                val clean = raw
                    .replace("[PRESET:PC]", "")
                    .replace("[PRESET:CONSOLE]", "")
                    .trim()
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

    suspend fun translatePageTextToArabic(pageSnippet: String): AiResult<String> {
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
        return generateText(prompt)
    }

    suspend fun troubleshootPlayback(
        issueDescription: String,
        contextInfo: String,
        isArabic: Boolean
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
        return generateText(prompt)
    }

    suspend fun smartSearch(
        query: String,
        sites: List<GameSite>,
        offlineGames: List<OfflineGame>,
        isArabic: Boolean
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
        return generateText(prompt)
    }

    private suspend fun generateText(prompt: String): AiResult<String> = withContext(Dispatchers.IO) {
        val apiKey = secureKeyManager.getDecryptedGeminiApiKey()
        if (apiKey.isNullOrBlank()) {
            return@withContext AiResult.Error(
                messageAr = "لم يتم إدخال مفتاح Gemini API. أضفه بأمان من قسم الذكاء الاصطناعي في الإعدادات.",
                messageEn = "Gemini API key is not set. Enter your key in Settings -> AI."
            )
        }
        if (!context.isNetworkAvailable()) {
            return@withContext AiResult.Error(
                messageAr = "لا يوجد اتصال بالإنترنت لاستخدام مساعد الذكاء الاصطناعي حالياً.",
                messageEn = "No internet connection available for AI assistant."
            )
        }

        runCatching {
            val url = URL("$endpointBase?key=$apiKey")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 25000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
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
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(bodyJson.toString())
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()

            if (code !in 200..299) {
                val errMsg = runCatching {
                    JSONObject(responseText).optJSONObject("error")?.optString("message")
                }.getOrNull() ?: "HTTP $code"
                return@withContext AiResult.Error(
                    messageAr = "تعذر الاتصال بخدمة Gemini ($errMsg). تحقق من صحة المفتاح.",
                    messageEn = "Gemini API error ($errMsg). Check your API key."
                )
            }

            val root = JSONObject(responseText)
            val candidates = root.optJSONArray("candidates")
            val text = candidates
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                ?.trim()

            if (text.isNullOrBlank()) {
                AiResult.Error(
                    "لم يتم استلام رد من المساعد، حاول مرة أخرى.",
                    "Empty response from Gemini, please try again."
                )
            } else {
                AiResult.Success(text)
            }
        }.getOrElse { err ->
            AiResult.Error(
                messageAr = "حدث خطأ أثناء الاتصال بالذكاء الاصطناعي: ${err.localizedMessage ?: "خطأ غير معروف"}",
                messageEn = "AI request failed: ${err.localizedMessage ?: "Unknown error"}"
            )
        }
    }
}
