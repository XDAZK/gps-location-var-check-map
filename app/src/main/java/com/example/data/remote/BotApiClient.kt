package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class BotSendResult(
    val success: Boolean,
    val httpCode: Int?,
    val summary: String,
)

class BotApiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build(),
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun sendMessage(
        apiUrl: String,
        chatId: String,
        text: String,
    ): BotSendResult = withContext(Dispatchers.IO) {
        val cleanUrl = apiUrl.trim()
        val cleanChatId = chatId.trim()

        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            return@withContext BotSendResult(
                success = false,
                httpCode = null,
                summary = "URL API không hợp lệ (cần http:// hoặc https://)",
            )
        }
        if (cleanChatId.isEmpty()) {
            return@withContext BotSendResult(
                success = false,
                httpCode = null,
                summary = "Chưa cấu hình Chat ID nhận tin",
            )
        }

        val payload = JSONObject().apply {
            put("chat_id", cleanChatId)
            put("text", text)
        }.toString()

        val request = Request.Builder()
            .url(cleanUrl)
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody(jsonMediaType))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val code = response.code
                val rawBody = response.body?.string().orEmpty()

                if (!response.isSuccessful) {
                    val detail = extractErrorDescription(rawBody) ?: "HTTP $code ${response.message}".trim()
                    return@withContext BotSendResult(
                        success = false,
                        httpCode = code,
                        summary = detail.take(180),
                    )
                }

                // Zalo Bot API can return HTTP 200 with { "ok": false, "description": "..." }
                val apiOk = parseApiOkFlag(rawBody)
                if (apiOk == false) {
                    val desc = extractErrorDescription(rawBody) ?: "Bot API trả về ok=false"
                    return@withContext BotSendResult(
                        success = false,
                        httpCode = code,
                        summary = desc.take(180),
                    )
                }

                BotSendResult(
                    success = true,
                    httpCode = code,
                    summary = "Gửi thành công (HTTP $code)",
                )
            }
        } catch (e: IOException) {
            BotSendResult(
                success = false,
                httpCode = null,
                summary = "Lỗi mạng: ${e.localizedMessage ?: "Không thể kết nối máy chủ"}".take(180),
            )
        } catch (e: IllegalArgumentException) {
            BotSendResult(
                success = false,
                httpCode = null,
                summary = "Định dạng URL không hợp lệ: ${e.localizedMessage ?: ""}".trim().take(180),
            )
        } catch (e: Exception) {
            BotSendResult(
                success = false,
                httpCode = null,
                summary = "Lỗi không xác định: ${e.localizedMessage ?: e.javaClass.simpleName}".take(180),
            )
        }
    }

    private fun parseApiOkFlag(rawBody: String): Boolean? {
        if (rawBody.isBlank()) return null
        return runCatching {
            val json = JSONObject(rawBody)
            if (json.has("ok")) json.getBoolean("ok") else null
        }.getOrNull()
    }

    private fun extractErrorDescription(rawBody: String): String? {
        if (rawBody.isBlank()) return null
        return runCatching {
            val json = JSONObject(rawBody)
            json.optString("description")
                .ifBlank { json.optString("message") }
                .ifBlank { json.optString("error") }
                .takeIf { it.isNotBlank() }
        }.getOrNull() ?: rawBody.take(140)
    }
}
