package top.hugstars.phonestatus

import android.app.Application
import android.content.Context
import top.hugstars.phonestatus.config.ConfigStore
import top.hugstars.phonestatus.data.HistoryStore

/**
 * 全局单例容器，供 Activity、ViewModel 与后台接收器共享
 */
object AppGraph {
    @Volatile
    private var initialized = false

    lateinit var configStore: ConfigStore
        private set
    lateinit var historyStore: HistoryStore
        private set
    lateinit var uploadManager: StatusUploadManager
        private set

    /**
     * 初始化全局依赖，可重复调用
     * @param context 任意应用相关 Context
     */
    @Synchronized
    fun init(context: Context) {
        if (initialized) return
        val app = context.applicationContext
        configStore = ConfigStore(app)
        historyStore = HistoryStore(app)
        uploadManager = StatusUploadManager(app)
        initialized = true
    }
}

/**
 * 应用入口
 */
class PhoneStatusApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
        LauncherIconManager.apply(this, AppGraph.configStore.state.value.hideLauncherIcon)
    }
}
