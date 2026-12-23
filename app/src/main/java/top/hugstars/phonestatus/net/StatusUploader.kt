package top.hugstars.phonestatus.net

import android.os.SystemClock
import top.hugstars.phonestatus.collect.StatusCollector
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.nio.charset.StandardCharsets

/**
 * 一次 HTTP 上传的结果
 * @property isTimeout 是否因请求超时失败
 */
data class UploadHttpResult(
    val success: Boolean,
    val httpCode: Int?,
    val response: String,
    val message: String,
    val durationMs: Long,
    val isTimeout: Boolean = false
)

/**
 * 极简 JSON POST 上传器，基于 HttpURLConnection，避免引入额外网络库
 */
object StatusUploader {
    /**
     * 校验上传地址是否为合法 HTTP(S) URL
     * @param raw 原始地址
     * @returns 是否可用
     */
    fun isValidEndpoint(raw: String): Boolean {
        val text = raw.trim()
        if (text.isEmpty()) return false
        return runCatching {
            val url = URL(text)
            (url.protocol == "http" || url.protocol == "https") && !url.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    /**
     * 上传 JSON 数据
     * @param endpoint 目标地址
     * @param jsonBody JSON 文本
     * @param timeoutSeconds 超时秒数
     * @returns 上传结果
     */
    fun upload(endpoint: String, jsonBody: String, timeoutSeconds: Int): UploadHttpResult {
        val started = SystemClock.elapsedRealtime()
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = timeoutSeconds.coerceIn(1, 120) * 1000
                readTimeout = timeoutSeconds.coerceIn(1, 120) * 1000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "PhoneStatusProbe/1.0")
            }
            val bytes = jsonBody.toByteArray(StandardCharsets.UTF_8)
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.outputStream.use { it.write(bytes) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { input ->
                val reader = BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8))
                val builder = StringBuilder()
                val buffer = CharArray(1024)
                while (builder.length < 4096) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    builder.append(buffer, 0, count)
                }
                builder.toString().take(4096)
            } ?: ""
            val success = code in 200..299
            UploadHttpResult(
                success = success,
                httpCode = code,
                response = body,
                message = if (success) "上传成功" else "HTTP $code",
                durationMs = SystemClock.elapsedRealtime() - started
            )
        } catch (e: Exception) {
            val reason = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
            val isTimeout = e is SocketTimeoutException ||
                e.cause is SocketTimeoutException ||
                reason.contains("timeout", ignoreCase = true) ||
                reason.contains("timed out", ignoreCase = true)
            UploadHttpResult(
                success = false,
                httpCode = null,
                response = "",
                message = "请求失败：$reason",
                durationMs = SystemClock.elapsedRealtime() - started,
                isTimeout = isTimeout
            )
        } finally {
            connection?.disconnect()
        }
    }
}
