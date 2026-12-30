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

    /**
     * Gửi tới một hoặc nhiều Chat ID. Nhiều ID thì tách bằng dấu phẩy hoặc chấm phẩy,
     * ví dụ "123, 456; 789" -> gửi lần lượt cho từng người và tổng hợp kết quả.
     */
    suspend fun sendMessage(
        apiUrl: String,
        chatId: String,
        text: String,
    ): BotSendResult = withContext(Dispatchers.IO) {
        val cleanUrl = apiUrl.trim()

        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            return@withContext BotSendResult(
                success = false,
                httpCode = null,
                summary = "URL API không hợp lệ (cần http:// hoặc https://)",
            )
        }

        val ids = parseChatIds(chatId)
        if (ids.isEmpty()) {
            return@withContext BotSendResult(
                success = false,
                httpCode = null,
                summary = "Chưa cấu hình Chat ID nhận tin",
            )
        }

        if (ids.size == 1) {
            return@withContext sendOne(cleanUrl, ids.first(), text)
        }

        // Nhiều người nhận: gửi lần lượt, tổng hợp lại.
        val results = ids.map { id -> id to sendOne(cleanUrl, id, text) }
        val okCount = results.count { it.second.success }
        val allOk = okCount == ids.size
        val summary = if (allOk) {
            "Gửi thành công tới $okCount/${ids.size} người nhận"
        } else {
            val failDetail = results
                .filter { !it.second.success }
                .joinToString("; ") { "${it.first}: ${it.second.summary}" }
            "Gửi $okCount/${ids.size} người. Lỗi: $failDetail"
        }
        // Lấy mã HTTP của lỗi đầu tiên nếu có, ngược lại của người đầu tiên.
        val httpCode = results.firstOrNull { !it.second.success }?.second?.httpCode
            ?: results.first().second.httpCode

        BotSendResult(
            success = allOk,
            httpCode = httpCode,
            summary = summary.take(300),
        )
    }

    /** Tách chuỗi Chat ID bằng dấu phẩy/chấm phẩy/xuống dòng, bỏ trùng và khoảng trắng. */
    private fun parseChatIds(raw: String): List<String> =
        raw.split(',', ';', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    private suspend fun sendOne(
        cleanUrl: String,
        chatId: String,
        text: String,
    ): BotSendResult = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("chat_id", chatId)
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
