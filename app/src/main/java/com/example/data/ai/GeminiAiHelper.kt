package com.example.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiAiHelper {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private const val MODEL = "gemini-2.5-flash"

    suspend fun generateResponse(apiKey: String, prompt: String): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("مفتاح الذكاء الاصطناعي (Gemini API Key) غير مُدخل في الإعدادات."))
        }
        runCatching {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent?key=$apiKey"
            val jsonBody = JSONObject().apply {
                put("contents", JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(
                        JSONObject().put("text", prompt)
                    ))
                ))
            }
            val body = jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url(url)
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                val responseString = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    throw Exception("خطأ من خادم الذكاء الاصطناعي (${response.code}): $responseString")
                }
                val root = JSONObject(responseString)
                val candidates = root.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val content = candidates.getJSONObject(0).optJSONObject("content")
                    val parts = content?.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        return@withContext Result.success(parts.getJSONObject(0).optString("text", ""))
                    }
                }
                throw Exception("لم يتم استلام رد صالح من نموذج الذكاء الاصطناعي.")
            }
        }
    }

    suspend fun recommendGame(apiKey: String, moodOrGenre: String, isArabic: Boolean): Result<String> {
        val prompt = if (isArabic) {
            "اقترح 3 ألعاب ممتازة وممتعة بناءً على هذا الوصف أو المزاج: \"$moodOrGenre\". اذكر اسم كل لعبة مع نبذة مختصرة عن سبب اختيارها باللغة العربية."
        } else {
            "Recommend 3 great games based on this mood/genre: \"$moodOrGenre\". Provide brief descriptions in English."
        }
        return generateResponse(apiKey, prompt)
    }

    suspend fun explainGameControls(apiKey: String, gameName: String, isArabic: Boolean): Result<String> {
        val prompt = if (isArabic) {
            "اشرح طريقة لعب وأزرار التحكم الأساسية للعبة \"$gameName\" بشكل مختصر وواضح باللغة العربية، واقترح أفضل توزيع للأزرار."
        } else {
            "Explain gameplay and control buttons for \"$gameName\" briefly in English."
        }
        return generateResponse(apiKey, prompt)
    }

    suspend fun translateText(apiKey: String, text: String): Result<String> {
        val prompt = "Translate the following game text accurately into clear Arabic:\n\n$text"
        return generateResponse(apiKey, prompt)
    }

    suspend fun troubleshootGame(apiKey: String, issueDescription: String, isArabic: Boolean): Result<String> {
        val prompt = if (isArabic) {
            "يواجه المستخدم هذه المشكلة أثناء اللعب: \"$issueDescription\". اقترح حلولاً عملية داخل التطبيق (مثل تفعيل وضع سطح المكتب، مسح الكاش، تغيير إعدادات المتصفح أو يد التحكم) باللغة العربية."
        } else {
            "Troubleshoot this gaming issue and suggest solutions: \"$issueDescription\"."
        }
        return generateResponse(apiKey, prompt)
    }
}
