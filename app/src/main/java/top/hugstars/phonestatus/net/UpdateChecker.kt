package top.hugstars.phonestatus.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.nio.charset.StandardCharsets

/**
 * 检测接口返回的远端版本信息
 * @property version 规范化后的版本号，例如 1.2.0
 * @property downloadUrl 下载地址，未提供时为 null
 * @property notes 更新说明
 */
data class RemoteRelease(
    val version: String,
    val downloadUrl: String?,
    val notes: String
)

/** 版本检查界面状态 */
sealed class UpdateState {
    /** 尚未检查或配置已变化 */
    data object Idle : UpdateState()

    /** 正在请求检测接口 */
    data object Checking : UpdateState()

    /**
     * 当前已是最新版本
     * @property currentVersion 当前安装版本
     */
    data class UpToDate(val currentVersion: String) : UpdateState()

    /**
     * 发现新版本
     * @property currentVersion 当前安装版本
     * @property latestVersion 远端最新版本
     * @property downloadUrl 浏览器下载地址，未提供时为 null
     * @property notes 更新说明
     */
    data class Available(
        val currentVersion: String,
        val latestVersion: String,
        val downloadUrl: String?,
        val notes: String
    ) : UpdateState()

    /**
     * 检查失败
     * @property message 展示给用户的错误说明
     */
    data class Failed(val message: String) : UpdateState()
}

/**
 * 基于 HttpURLConnection 的版本更新检测器
 */
object UpdateChecker {
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 10_000
    private const val MAX_RESPONSE_CHARS = 64 * 1024
    private const val MAX_NOTES_CHARS = 2_000

    private val VERSION_PATTERN = Regex("""^[vV]?(\d+(?:\.\d+)*)(?:[-+].*)?$""")
    private val VERSION_KEYS = listOf(
        "version", "latestVersion", "latest_version", "versionName", "version_name",
        "tag_name", "tag", "latest"
    )
    private val DIRECT_DOWNLOAD_KEYS = listOf(
        "downloadUrl", "download_url", "download", "apkUrl", "apk_url", "apk",
        "browser_download_url"
    )
    private val PAGE_DOWNLOAD_KEYS = listOf("html_url", "releaseUrl", "release_url", "link")
    private val NOTES_KEYS = listOf(
        "notes", "body", "changelog", "releaseNotes", "release_notes",
        "description", "desc", "message"
    )

    /**
     * 请求更新检测地址并比较版本号
     * @param checkUrl 更新检测接口地址
     * @param configuredDownloadUrl 固定下载地址，非空时优先使用
     * @param currentVersion 当前安装版本
     * @returns 更新检查状态
     */
    suspend fun check(
        checkUrl: String,
        configuredDownloadUrl: String,
        currentVersion: String
    ): UpdateState = withContext(Dispatchers.IO) {
        val url = checkUrl.trim()
        if (!StatusUploader.isValidEndpoint(url)) {
            return@withContext UpdateState.Failed("更新检测地址尚未配置")
        }
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json, text/plain;q=0.9, */*;q=0.8")
                setRequestProperty("User-Agent", "PhoneStatusProbe/$currentVersion")
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext UpdateState.Failed("检测失败：HTTP $code")
            }
            val body = readLimited(connection)
            val fallbackDownload = configuredDownloadUrl.trim().takeIf { it.isNotEmpty() }
            val release = parseRelease(body, fallbackDownload)
                ?: return@withContext UpdateState.Failed("检测失败：响应中缺少有效版本号")
            if (compareVersions(release.version, currentVersion) > 0) {
                UpdateState.Available(
                    currentVersion = currentVersion,
                    latestVersion = release.version,
                    downloadUrl = release.downloadUrl,
                    notes = release.notes
                )
            } else {
                UpdateState.UpToDate(currentVersion)
            }
        } catch (e: SocketTimeoutException) {
            UpdateState.Failed("检测超时，请检查网络或检测地址")
        } catch (e: Exception) {
            val reason = e.message?.trim().orEmpty().ifBlank { e.javaClass.simpleName }
            UpdateState.Failed("检测失败：$reason")
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * 解析检测接口响应，支持自定义 JSON、GitHub Releases API 与纯文本版本号
     * @param body 响应正文
     * @param configuredDownloadUrl 用户配置的下载地址，非空时优先使用
     * @returns 解析结果，无法识别时返回 null
     */
    fun parseRelease(body: String, configuredDownloadUrl: String?): RemoteRelease? {
        val text = body.trim().removePrefix("\uFEFF")
        if (text.isEmpty()) return null
        val json = runCatching { JSONObject(text) }.getOrNull()
            ?: return parsePlainTextRelease(text, configuredDownloadUrl)
        val nested = listOf("data", "release", "latest")
            .mapNotNull { json.optJSONObject(it) }
        val candidates = nested + json
        var version: String? = null
        var downloadUrl: String? = null
        var notes = ""
        for (candidate in candidates) {
            if (version == null) {
                version = normalizeVersion(firstString(candidate, VERSION_KEYS).orEmpty())
                    .takeIf { it.isNotBlank() }
            }
            if (downloadUrl == null) {
                downloadUrl = firstValidUrl(candidate, DIRECT_DOWNLOAD_KEYS)
                    ?: apkAssetUrl(candidate)
                    ?: firstValidUrl(candidate, PAGE_DOWNLOAD_KEYS)
                    ?: firstValidUrl(candidate, listOf("url"))
            }
            if (notes.isBlank()) {
                notes = firstString(candidate, NOTES_KEYS).orEmpty()
            }
        }
        val resolvedVersion = version ?: return null
        return RemoteRelease(
            version = resolvedVersion,
            downloadUrl = fixedDownloadUrl(configuredDownloadUrl) ?: downloadUrl,
            notes = notes.take(MAX_NOTES_CHARS).trim()
        )
    }

    /**
     * 比较两个版本号的大小
     * @param left 版本号
     * @param right 版本号
     * @returns 负数表示 left 更旧，0 表示相同，正数表示 left 更新
     */
    fun compareVersions(left: String, right: String): Int {
        val leftParts = versionParts(left)
        val rightParts = versionParts(right)
        val size = maxOf(leftParts.size, rightParts.size)
        for (index in 0 until size) {
            val leftValue = leftParts.getOrElse(index) { 0 }
            val rightValue = rightParts.getOrElse(index) { 0 }
            if (leftValue != rightValue) return leftValue.compareTo(rightValue)
        }
        return 0
    }

    /**
     * 规范化版本号，去掉前导 v 与预发布后缀
     * @param raw 原始版本文本
     * @returns 纯数字点分版本号，无法解析时返回空串
     */
    fun normalizeVersion(raw: String): String {
        val match = VERSION_PATTERN.matchEntire(raw.trim()) ?: return ""
        return match.groupValues[1]
    }

    /**
     * 读取受限长度的响应正文
     * @param connection 已建立连接的 HTTP 连接
     * @returns UTF-8 文本
     */
    private fun readLimited(connection: HttpURLConnection): String {
        return connection.inputStream.use { input ->
            InputStreamReader(input, StandardCharsets.UTF_8).use { reader ->
                val builder = StringBuilder()
                val buffer = CharArray(2048)
                while (builder.length < MAX_RESPONSE_CHARS) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    val remain = MAX_RESPONSE_CHARS - builder.length
                    builder.append(buffer, 0, minOf(count, remain))
                }
                builder.toString()
            }
        }
    }

    /**
     * 解析纯文本响应（首行版本号）
     * @param text 响应正文
     * @param configuredDownloadUrl 用户配置的下载地址
     * @returns 解析结果，无法识别时返回 null
     */
    private fun parsePlainTextRelease(
        text: String,
        configuredDownloadUrl: String?
    ): RemoteRelease? {
        val firstLine = text.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }
            ?: return null
        val version = normalizeVersion(firstLine)
        if (version.isBlank()) return null
        return RemoteRelease(version, fixedDownloadUrl(configuredDownloadUrl), "")
    }

    /**
     * 校验用户配置的固定下载地址
     * @param raw 原始地址
     * @returns 合法地址，未配置或非法时返回 null
     */
    private fun fixedDownloadUrl(raw: String?): String? = raw
        ?.trim()
        ?.takeIf { it.isNotBlank() && StatusUploader.isValidEndpoint(it) }

    /**
     * 拆分版本号的数字段
     * @param version 版本号
     * @returns 数字段列表
     */
    private fun versionParts(version: String): List<Int> {
        val normalized = normalizeVersion(version)
        if (normalized.isBlank()) return emptyList()
        return normalized.split('.').map { it.toIntOrNull() ?: 0 }
    }

    /**
     * 从 JSON 对象中按候选键读取第一个非空字符串或数字
     * @param obj JSON 对象
     * @param keys 候选键
     * @returns 文本，不存在时返回 null
     */
    private fun firstString(obj: JSONObject, keys: List<String>): String? {
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val value = obj.opt(key) ?: continue
            val text = when (value) {
                is String -> value
                is Number -> value.toString()
                else -> continue
            }.trim()
            if (text.isNotEmpty()) return text
        }
        return null
    }

    /**
     * 从 JSON 对象中读取第一个合法的 HTTP(S) 地址
     * @param obj JSON 对象
     * @param keys 候选键
     * @returns 地址，不存在或非法时返回 null
     */
    private fun firstValidUrl(obj: JSONObject, keys: List<String>): String? {
        return firstString(obj, keys)?.takeIf { StatusUploader.isValidEndpoint(it) }
    }

    /**
     * 从 GitHub Releases 的 assets 中查找 APK 下载地址
     * @param obj Releases JSON 对象
     * @returns 地址，未提供时返回 null
     */
    private fun apkAssetUrl(obj: JSONObject): String? {
        val assets = obj.optJSONArray("assets") ?: return null
        var fallback: String? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val url = firstValidUrl(
                asset,
                listOf("browser_download_url", "download_url", "url")
            ) ?: continue
            val name = firstString(asset, listOf("name", "filename", "file_name")).orEmpty()
            val cleanUrl = url.substringBefore('?')
            if (name.endsWith(".apk", ignoreCase = true) ||
                cleanUrl.endsWith(".apk", ignoreCase = true)
            ) {
                return url
            }
            if (fallback == null) fallback = url
        }
        return fallback
    }
}
