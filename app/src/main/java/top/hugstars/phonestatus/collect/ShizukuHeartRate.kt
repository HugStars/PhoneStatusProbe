package top.hugstars.phonestatus.collect

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import rikka.shizuku.Shizuku
import top.hugstars.phonestatus.BuildConfig
import top.hugstars.phonestatus.IHeartRateUserService

/**
 * 通过 Shizuku 用户服务读取小米运动健康本地心率
 */
object ShizukuHeartRate {
    private const val TAG = "ShizukuHeartRate"
    private const val BIND_TIMEOUT_MS = 5_000L

    private val mutex = Mutex()

    @Volatile
    private var service: IHeartRateUserService? = null

    @Volatile
    private var pending: CompletableDeferred<IHeartRateUserService?>? = null

    private var cachedArgs: Shizuku.UserServiceArgs? = null

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val instance = if (binder != null && binder.pingBinder()) {
                IHeartRateUserService.Stub.asInterface(binder)
            } else {
                null
            }
            service = instance
            pending?.complete(instance)
            pending = null
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            pending?.complete(null)
            pending = null
        }
    }

    /**
     * 查询最新心率
     * @param context 应用上下文
     * @returns 含 bpm 与 time（毫秒）的 JSON，失败或未授权返回 null
     */
    suspend fun queryLatest(context: Context): JSONObject? = mutex.withLock {
        if (!Permissions.isShizukuReady()) return null
        val instance = withContext(Dispatchers.IO) { ensureService(context) } ?: return null
        val text = withContext(Dispatchers.IO) {
            runCatching { instance.queryLatestHeartRate() }
                .onFailure { Log.w(TAG, "心率服务调用失败：${it.javaClass.simpleName} ${it.message}") }
                .getOrNull()
        } ?: return null
        parseHeartRate(text)
    }

    /**
     * 确保用户服务已绑定
     * @param context 应用上下文
     * @returns 用户服务接口，失败返回 null
     */
    private suspend fun ensureService(context: Context): IHeartRateUserService? {
        service?.let { existing ->
            if (existing.asBinder().pingBinder()) return existing
            service = null
        }
        val deferred = CompletableDeferred<IHeartRateUserService?>()
        pending = deferred
        try {
            val args = cachedArgs ?: buildArgs(context).also { cachedArgs = it }
            Shizuku.bindUserService(args, connection)
            return withTimeoutOrNull(BIND_TIMEOUT_MS) { deferred.await() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w(TAG, "Shizuku 用户服务绑定失败：${e.javaClass.simpleName} ${e.message}")
            return null
        } finally {
            if (pending === deferred) pending = null
        }
    }

    /**
     * 构建用户服务的绑定参数
     * @param context 应用上下文
     * @returns 用户服务参数
     */
    private fun buildArgs(context: Context): Shizuku.UserServiceArgs =
        Shizuku.UserServiceArgs(
            ComponentName(context.packageName, HeartRateUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("heart_rate")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)

    /**
     * 解析用户服务返回的「bpm|timestamp」
     * @param text 用户服务返回文本
     * @returns 含 bpm 与 time 的 JSON，无效数据返回 null
     */
    private fun parseHeartRate(text: String): JSONObject? {
        val parts = text.trim().split('|')
        val bpm = parts.getOrNull(0)?.toIntOrNull() ?: return null
        if (bpm !in 20..260) return null
        val time = parts.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0L }
            ?: System.currentTimeMillis()
        return JSONObject().apply {
            put("bpm", bpm)
            put("time", time)
        }
    }
}
