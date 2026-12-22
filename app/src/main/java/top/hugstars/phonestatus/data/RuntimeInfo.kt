package top.hugstars.phonestatus.data

import android.app.ActivityManager
import android.content.Context
import android.os.Debug
import android.os.Process
import android.os.SystemClock
import java.io.File
import java.util.Locale

/**
 * 应用运行时资源快照
 * @property totalPssKb 当前进程总 PSS（KB）
 * @property javaHeapKb Java 堆 PSS（KB）
 * @property nativeHeapKb Native 堆 PSS（KB）
 * @property dataBytes 应用数据目录占用字节数（不含缓存）
 * @property systemAvailBytes 设备可用内存字节数
 * @property systemTotalBytes 设备总内存字节数
 * @property processUptimeMs 当前进程已运行时长（毫秒）
 * @property javaHeapUsedBytes Java 堆已用字节数
 * @property javaHeapMaxBytes Java 堆最大可分配字节数
 * @property sampledAt 采样时间戳
 */
data class RuntimeSnapshot(
    val totalPssKb: Int = 0,
    val javaHeapKb: Int = 0,
    val nativeHeapKb: Int = 0,
    val dataBytes: Long = 0L,
    val systemAvailBytes: Long = 0L,
    val systemTotalBytes: Long = 0L,
    val processUptimeMs: Long = 0L,
    val javaHeapUsedBytes: Long = 0L,
    val javaHeapMaxBytes: Long = 0L,
    val sampledAt: Long = 0L
)

/**
 * 采集当前应用的内存与存储占用信息
 */
object RuntimeInfoSampler {
    /**
     * 采集一次运行时资源快照
     * @param context 应用上下文
     * @returns 资源快照
     */
    fun sample(context: Context): RuntimeSnapshot {
        val app = context.applicationContext
        val memoryInfo = Debug.MemoryInfo()
        runCatching { Debug.getMemoryInfo(memoryInfo) }
        val systemInfo = ActivityManager.MemoryInfo()
        runCatching {
            app.getSystemService(ActivityManager::class.java)?.getMemoryInfo(systemInfo)
        }
        val startedAt = runCatching { Process.getStartElapsedRealtime() }.getOrDefault(0L)
        val uptime = if (startedAt > 0L) {
            (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(0L)
        } else {
            0L
        }
        val runtime = Runtime.getRuntime()
        val javaUsed = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
        val javaMax = runtime.maxMemory().coerceAtLeast(0L)
        return RuntimeSnapshot(
            totalPssKb = memoryInfo.totalPss,
            javaHeapKb = memoryInfo.dalvikPss,
            nativeHeapKb = memoryInfo.nativePss,
            dataBytes = appDataSize(app),
            systemAvailBytes = systemInfo.availMem,
            systemTotalBytes = systemInfo.totalMem,
            processUptimeMs = uptime,
            javaHeapUsedBytes = javaUsed,
            javaHeapMaxBytes = javaMax,
            sampledAt = System.currentTimeMillis()
        )
    }

    /**
     * 统计应用数据目录大小，跳过缓存目录
     * @param context 应用上下文
     * @returns 字节数
     */
    private fun appDataSize(context: Context): Long {
        return runCatching {
            val skip = setOf(context.cacheDir, context.codeCacheDir)
            dirSize(context.dataDir, skip)
        }.getOrDefault(0L)
    }

    /**
     * 递归统计目录大小
     * @param dir 目录
     * @param skip 需要跳过的目录集合
     * @returns 字节数
     */
    private fun dirSize(dir: File, skip: Set<File>): Long {
        if (!dir.exists() || dir in skip) return 0L
        var total = 0L
        dir.listFiles()?.forEach { file ->
            total += if (file.isDirectory) dirSize(file, skip) else file.length()
        }
        return total
    }
}

/**
 * 格式化字节数
 * @param bytes 字节数
 * @returns 人类可读文本，例如 1.5 MB
 */
fun formatByteCount(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

/**
 * 格式化进程运行时长
 * @param uptimeMs 毫秒数
 * @returns 人类可读文本，例如 1 小时 2 分
 */
fun formatProcessUptime(uptimeMs: Long): String {
    val totalSeconds = (uptimeMs / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0L -> "$hours 小时 $minutes 分"
        minutes > 0L -> "$minutes 分 $seconds 秒"
        else -> "$seconds 秒"
    }
}
