package top.hugstars.phonestatus

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import top.hugstars.phonestatus.config.CollectItem
import top.hugstars.phonestatus.collect.PermissionState
import top.hugstars.phonestatus.collect.Permissions
import top.hugstars.phonestatus.collect.StatusCollector
import top.hugstars.phonestatus.config.AppConfig
import top.hugstars.phonestatus.config.ConfigStore
import top.hugstars.phonestatus.config.QuietConfig
import top.hugstars.phonestatus.config.ThemeMode
import top.hugstars.phonestatus.config.UpdateConfig
import top.hugstars.phonestatus.data.HistoryState
import top.hugstars.phonestatus.data.RuntimeInfoSampler
import top.hugstars.phonestatus.data.RuntimeSnapshot
import top.hugstars.phonestatus.data.WakeupState
import top.hugstars.phonestatus.net.StatusUploader
import top.hugstars.phonestatus.net.UpdateChecker
import top.hugstars.phonestatus.net.UpdateState
import top.hugstars.phonestatus.work.ScheduleManager

/**
 * 应用主 ViewModel
 * @param application 应用实例
 */
class StatusViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val configStore: ConfigStore
        get() = AppGraph.configStore
    private val historyStore
        get() = AppGraph.historyStore

    val config: StateFlow<AppConfig>

    val history: StateFlow<HistoryState>

    val wakeup: StateFlow<WakeupState>

    private val _runtime = MutableStateFlow(RuntimeSnapshot())
    val runtime: StateFlow<RuntimeSnapshot> = _runtime.asStateFlow()

    private val _permissions = MutableStateFlow(PermissionState())
    val permissions: StateFlow<PermissionState> = _permissions.asStateFlow()

    private val _previews = MutableStateFlow<Map<CollectItem, String>>(emptyMap())
    val previews: StateFlow<Map<CollectItem, String>> = _previews.asStateFlow()

    private val _previewIssues = MutableStateFlow<List<String>>(emptyList())
    val previewIssues: StateFlow<List<String>> = _previewIssues.asStateFlow()

    private val _previewUpdatedAt = MutableStateFlow(0L)
    val previewUpdatedAt: StateFlow<Long> = _previewUpdatedAt.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _nextAlarmAt = MutableStateFlow(0L)
    val nextAlarmAt: StateFlow<Long> = _nextAlarmAt.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var previewJob: Job? = null
    private var updateJob: Job? = null

    init {
        AppGraph.init(application)
        config = configStore.state
        history = historyStore.state
        wakeup = AppGraph.wakeupStore.state
        ensureSchedule()
        refreshSystemState()
        refreshRuntimeInfo()
    }

    /**
     * 检查定时采集闹钟是否缺失或已过期，必要时重新调度
     */
    fun ensureSchedule() {
        val current = configStore.state.value
        val now = System.currentTimeMillis()
        val next = ScheduleManager.nextAlarmAt(app)
        if (current.isRunning && (next <= now || !ScheduleManager.isScheduled(app))) {
            ScheduleManager.reschedule(app, current)
        }
        _nextAlarmAt.value = ScheduleManager.nextAlarmAt(app)
    }

    /**
     * 刷新权限与调度状态
     */
    fun refreshSystemState() {
        viewModelScope.launch(Dispatchers.IO) {
            _permissions.value = Permissions.snapshot(app)
            _nextAlarmAt.value = ScheduleManager.nextAlarmAt(app)
        }
    }

    /**
     * 刷新内存、存储占用与下次唤醒时间
     */
    fun refreshRuntimeInfo() {
        viewModelScope.launch(Dispatchers.IO) {
            _runtime.value = RuntimeInfoSampler.sample(app)
            _nextAlarmAt.value = ScheduleManager.nextAlarmAt(app)
        }
    }

    /** 触发一次 Java 堆回收并刷新运行信息 */
    fun releaseMemory() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                Runtime.getRuntime().gc()
                System.runFinalization()
                Thread.sleep(150L)
            }
            _runtime.value = RuntimeInfoSampler.sample(app)
            _messages.tryEmit("已触发内存回收并刷新")
        }
    }

    /**
     * 仅预览当前开启的采集项，不上传
     */
    fun refreshPreview() {
        previewJob?.cancel()
        _refreshing.value = true
        val nextJob = viewModelScope.launch(Dispatchers.IO, start = CoroutineStart.LAZY) {
            val self = coroutineContext[Job]
            try {
                val snapshot = StatusCollector.collect(app, configStore.state.value)
                _previews.value = snapshot.previews
                _previewIssues.value = snapshot.issues
                _previewUpdatedAt.value = System.currentTimeMillis()
            } catch (e: CancellationException) {
                throw e
            } catch (error: Throwable) {
                val message = error.message ?: error.javaClass.simpleName
                _previewIssues.value = listOf("预览采集失败：$message")
            } finally {
                if (previewJob === self) {
                    _refreshing.value = false
                }
            }
        }
        previewJob = nextJob
        nextJob.start()
    }

    /**
     * 切换单个采集项开关
     * @param item 采集项
     * @param enabled 是否开启
     */
    fun setItemEnabled(item: CollectItem, enabled: Boolean) {
        val next = configStore.update { current ->
            val items = current.enabledItems.toMutableSet()
            if (enabled) items += item else items -= item
            current.copy(enabledItems = items)
        }
        reschedule(next)
        refreshSystemState()
        refreshPreview()
        if (enabled) _messages.tryEmit("已开启：${item.title}")
    }

    /**
     * 切换自动采集总开关
     * @param enabled 是否开启
     */
    fun setAutoCollectEnabled(enabled: Boolean) {
        val current = configStore.state.value
        if (enabled) {
            if (!StatusUploader.isValidEndpoint(current.endpointUrl)) {
                _messages.tryEmit("请先在设置中填写合法的上传地址")
                return
            }
            if (!current.anyItemEnabled) {
                _messages.tryEmit("请至少开启一个采集项")
                return
            }
        }
        val next = configStore.update { it.copy(autoCollectEnabled = enabled) }
        reschedule(next)
        refreshSystemState()
        _messages.tryEmit(if (enabled) "自动采集已开启" else "自动采集已暂停")
    }

    /**
     * 保存上传接口和调度配置
     * @param endpoint 上传地址
     * @param intervalText 间隔文本（分钟）
     * @param timeoutText 超时文本（秒）
     * @param source 来源标识
     * @returns 错误提示，保存成功返回 null
     */
    fun saveUploadSettings(
        endpoint: String,
        intervalText: String,
        timeoutText: String,
        source: String
    ): String? {
        if (!StatusUploader.isValidEndpoint(endpoint)) {
            return "请输入合法的 http(s) 上传地址"
        }
        val interval = intervalText.trim().toIntOrNull()
        if (interval == null || interval !in 1..1440) {
            return "上传间隔需为 1~1440 的整数分钟"
        }
        val timeout = timeoutText.trim().toIntOrNull()
        if (timeout == null || timeout !in 1..60) {
            return "超时时间需为 1~60 的整数秒"
        }
        val next = configStore.update {
            it.copy(
                endpointUrl = endpoint.trim(),
                intervalMinutes = interval,
                timeoutSeconds = timeout,
                source = source.trim().ifBlank { "phone" }
            )
        }
        reschedule(next)
        refreshSystemState()
        _messages.tryEmit("上传设置已保存")
        return null
    }

    /** 请求预留的更新检测地址并比较版本 */
    fun checkForUpdate() {
        updateJob?.cancel()
        _updateState.value = UpdateState.Checking
        updateJob = viewModelScope.launch {
            _updateState.value = UpdateChecker.check(
                checkUrl = UpdateConfig.UPDATE_CHECK_URL,
                configuredDownloadUrl = UpdateConfig.UPDATE_DOWNLOAD_URL,
                currentVersion = BuildConfig.VERSION_NAME
            )
        }
    }

    /**
     * 设置锁屏后仅上传一次，并持久化
     * @param enabled 是否开启
     */
    fun setLockScreenUploadOnce(enabled: Boolean) {
        configStore.update { it.copy(lockScreenUploadOnce = enabled) }
        _messages.tryEmit(
            if (enabled) "已开启锁屏仅上传一次，亮屏后恢复定时上传" else "已关闭锁屏仅上传一次"
        )
    }

    /**
     * 设置外观主题模式并持久化
     * @param mode 主题模式
     */
    fun setThemeMode(mode: ThemeMode) {
        if (configStore.state.value.themeMode == mode) return
        configStore.update { it.copy(themeMode = mode) }
        _messages.tryEmit("主题已切换：${mode.label}")
    }

    /** 在跟随系统、亮色、暗色之间循环切换主题 */
    fun cycleThemeMode() {
        val next = when (configStore.state.value.themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        setThemeMode(next)
    }

    /**
     * 保存最近任务隐藏开关
     * @param hidden 是否隐藏
     */
    fun setHideFromRecents(hidden: Boolean) {
        configStore.update { it.copy(hideFromRecents = hidden) }
        _messages.tryEmit(if (hidden) "已从最近任务隐藏" else "已恢复显示在最近任务")
    }

    /**
     * 保存桌面图标隐藏开关并立即应用
     * @param hidden 是否隐藏
     */
    fun setHideLauncherIcon(hidden: Boolean) {
        LauncherIconManager.apply(app, hidden)
        configStore.update { it.copy(hideLauncherIcon = hidden) }
        _messages.tryEmit(
            if (hidden) "已隐藏桌面图标，请通过快捷设置磁贴进入" else "桌面图标已恢复"
        )
    }

    /**
     * 立即采集并上传
     */
    fun uploadNow() {
        if (_busy.value) return
        viewModelScope.launch(Dispatchers.IO) {
            _busy.value = true
            try {
                val outcome = AppGraph.uploadManager.runUpload("manual")
                outcome.snapshot?.let { snapshot ->
                    _previews.value = snapshot.previews
                    _previewIssues.value = snapshot.issues
                }
                _nextAlarmAt.value = ScheduleManager.nextAlarmAt(app)
                _messages.emit(outcome.message)
            } catch (e: Exception) {
                _messages.emit("上传失败：${e.message ?: e.javaClass.simpleName}")
            } finally {
                _busy.value = false
            }
        }
    }

    /**
     * 保存静默时段配置并刷新预览
     * @param quietConfig 全局与分项静默规则
     */
    fun saveQuietConfig(quietConfig: QuietConfig) {
        configStore.update { it.copy(quietConfig = quietConfig.normalized()) }
        refreshSystemState()
        refreshPreview()
        _messages.tryEmit("静默时段已保存")
    }

    /** 清空上传日志 */
    fun clearLogs() {
        historyStore.clearLogs()
        _messages.tryEmit("日志已清空")
    }

    /**
     * 通知 UI 展示提示
     * @param text 提示文本
     */
    fun showMessage(text: String) {
        _messages.tryEmit(text)
    }

    private fun reschedule(config: AppConfig) {
        ScheduleManager.reschedule(app, config)
        _nextAlarmAt.value = ScheduleManager.nextAlarmAt(app)
    }
}
