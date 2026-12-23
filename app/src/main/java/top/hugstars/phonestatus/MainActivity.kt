package top.hugstars.phonestatus

import android.Manifest
import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku
import top.hugstars.phonestatus.config.CollectItem
import top.hugstars.phonestatus.collect.Permissions
import top.hugstars.phonestatus.config.AppConfig
import top.hugstars.phonestatus.config.ThemeMode
import top.hugstars.phonestatus.data.UploadLog
import top.hugstars.phonestatus.ui.BottomNav
import top.hugstars.phonestatus.ui.DashboardScreen
import top.hugstars.phonestatus.ui.LicenseScreen
import top.hugstars.phonestatus.ui.LocalWashBackdrop
import top.hugstars.phonestatus.ui.LogDetailOverlay
import top.hugstars.phonestatus.ui.LogsScreen
import top.hugstars.phonestatus.ui.MainTab
import top.hugstars.phonestatus.ui.PhoneStatusTheme
import top.hugstars.phonestatus.ui.QuietHoursScreen
import top.hugstars.phonestatus.ui.RuntimeScreen
import top.hugstars.phonestatus.ui.SettingsScreen
import top.hugstars.phonestatus.ui.WashBackdropState
import top.hugstars.phonestatus.ui.WashCanvas
import top.hugstars.phonestatus.ui.missingPermissionHints

/**
 * 单 Activity + Compose 入口
 */
class MainActivity : ComponentActivity() {
    private val vm: StatusViewModel by viewModels()
    private var pendingEnableItem: CollectItem? = null

    private val shizukuPermissionListener = object : Shizuku.OnRequestPermissionResultListener {
        override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
            if (requestCode != SHIZUKU_PERMISSION_REQUEST_CODE) return
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            vm.showMessage(if (granted) "Shizuku 权限已授予" else "Shizuku 权限被拒绝")
            if (granted) {
                autoEnablePendingItem()
            } else if (pendingEnableItem == CollectItem.HEART_RATE) {
                pendingEnableItem = null
            }
            vm.refreshSystemState()
            vm.refreshPreview()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        applyHideFromRecents(AppGraph.configStore.state.value.hideFromRecents)
        setContent {
            val config by vm.config.collectAsStateWithLifecycle()
            val history by vm.history.collectAsStateWithLifecycle()
            val wakeup by vm.wakeup.collectAsStateWithLifecycle()
            val permissions by vm.permissions.collectAsStateWithLifecycle()
            val previews by vm.previews.collectAsStateWithLifecycle()
            val previewIssues by vm.previewIssues.collectAsStateWithLifecycle()
            val refreshing by vm.refreshing.collectAsStateWithLifecycle()
            val busy by vm.busy.collectAsStateWithLifecycle()
            val nextAlarmAt by vm.nextAlarmAt.collectAsStateWithLifecycle()
            val updateState by vm.updateState.collectAsStateWithLifecycle()
            var tab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
            var showLicense by rememberSaveable { mutableStateOf(false) }
            var showQuietHours by rememberSaveable { mutableStateOf(false) }
            var settingsFocus by remember { mutableStateOf<String?>(null) }
            var selectedLog by remember { mutableStateOf<UploadLog?>(null) }
            val settingsListState = rememberLazyListState()
            val washBackdrop = remember { WashBackdropState() }
            val context = LocalContext.current
            val darkTheme = when (config.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }

            LaunchedEffect(Unit) {
                vm.messages.collect { text ->
                    Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
                }
            }

            LaunchedEffect(config.hideFromRecents) {
                applyHideFromRecents(config.hideFromRecents)
            }

            LaunchedEffect(config.quietConfig) {
                if (!config.quietConfig.hasEnabledRule) return@LaunchedEffect
                var lastBlocked = CollectItem.values().map {
                    config.quietConfig.isItemBlocked(it, System.currentTimeMillis())
                }
                while (true) {
                    delay(15_000L)
                    val currentBlocked = CollectItem.values().map {
                        config.quietConfig.isItemBlocked(it, System.currentTimeMillis())
                    }
                    if (currentBlocked != lastBlocked) {
                        lastBlocked = currentBlocked
                        vm.refreshPreview()
                    }
                }
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            val refreshScope = rememberCoroutineScope()
            DisposableEffect(lifecycleOwner, config.hideFromRecents) {
                var delayedRefresh: Job? = null
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        autoDisableRevokedItems()
                        autoEnablePendingItem()
                        vm.ensureSchedule()
                        vm.refreshSystemState()
                        vm.refreshPreview()
                        vm.refreshRuntimeInfo()
                        applyHideFromRecents(config.hideFromRecents)
                        // 系统设置页返回后部分权限状态可能延迟生效，补一次刷新
                        delayedRefresh?.cancel()
                        delayedRefresh = refreshScope.launch {
                            delay(700L)
                            vm.refreshSystemState()
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    delayedRefresh?.cancel()
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            val openBrowserSettings = { intent: Intent, message: String? ->
                runCatching {
                    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    if (message != null) Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }.onFailure {
                    Toast.makeText(context, "无法打开系统设置", Toast.LENGTH_SHORT).show()
                }
                Unit
            }

            val openExternalUrl: (String) -> Unit = { rawUrl ->
                runCatching {
                    startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }.onFailure {
                    Toast.makeText(context, "无法打开浏览器或链接", Toast.LENGTH_SHORT).show()
                }
                Unit
            }
            val openNotificationAccess = {
                openBrowserSettings(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS), null)
                Unit
            }
            val openBackgroundLocation = {
                openBrowserSettings(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${context.packageName}")
                    ),
                    "请在权限中将位置改为「始终允许」"
                )
            }
            val openExactAlarm = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    openBrowserSettings(
                        Intent(
                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:${context.packageName}")
                        ),
                        null
                    )
                }
                Unit
            }
            val requestIgnoreBattery = {
                runCatching {
                    startActivity(
                        Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:${context.packageName}")
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }.onFailure {
                    runCatching {
                        startActivity(
                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
                Unit
            }
            val openAutoStart = {
                val miuiIntent = Intent().setComponent(
                    ComponentName(
                        "com.miui.securitycenter",
                        "com.miui.permcenter.autostart.AutoStartManagementActivity"
                    )
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val launched = runCatching {
                    startActivity(miuiIntent)
                    true
                }.getOrDefault(false)
                if (launched) {
                    Toast.makeText(context, "请在自启动管理中允许本应用", Toast.LENGTH_LONG).show()
                } else {
                    openBrowserSettings(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}")
                        ),
                        "请在权限管理中允许自启动"
                    )
                }
                Unit
            }
            val openShizukuManager = {
                val intent = context.packageManager
                    .getLaunchIntentForPackage("moe.shizuku.privileged.api")
                if (intent != null) {
                    openBrowserSettings(intent, "请在 Shizuku 管理器中为本应用授权")
                } else {
                    vm.showMessage("未找到 Shizuku 管理器")
                }
                Unit
            }
            val runtimeLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                val pending = pendingEnableItem
                if (pending != null) {
                    when {
                        isItemReady(pending) -> autoEnablePendingItem()
                        pending == CollectItem.LOCATION &&
                            Permissions.hasPreciseLocation(context) -> {
                            vm.showMessage("请将位置权限设为「始终允许」")
                            openBackgroundLocation()
                        }
                        else -> {
                            val permission = when (pending) {
                                CollectItem.NETWORK -> Manifest.permission.READ_PHONE_STATE
                                CollectItem.LOCATION -> Manifest.permission.ACCESS_FINE_LOCATION
                                CollectItem.EARPHONE -> Manifest.permission.BLUETOOTH_CONNECT
                                else -> null
                            }
                            val needSettings = permission != null &&
                                !shouldShowRequestPermissionRationale(permission)
                            if (needSettings) {
                                openBrowserSettings(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse("package:${context.packageName}")
                                    ),
                                    "请在系统设置中开启所需权限"
                                )
                            } else {
                                pendingEnableItem = null
                                vm.showMessage("授权未完成，采集项未开启")
                            }
                        }
                    }
                }
                vm.refreshSystemState()
                vm.refreshPreview()
            }
            val requestShizuku = {
                when {
                    !Permissions.isShizukuRunning() -> {
                        if (pendingEnableItem == CollectItem.HEART_RATE) pendingEnableItem = null
                        vm.showMessage("Shizuku 服务未运行，请先启动 Shizuku")
                    }
                    Permissions.isShizukuReady() -> {
                        if (pendingEnableItem == CollectItem.HEART_RATE) pendingEnableItem = null
                        vm.showMessage("Shizuku 权限已授予")
                    }
                    runCatching { Shizuku.isPreV11() }.getOrDefault(true) -> {
                        if (pendingEnableItem == CollectItem.HEART_RATE) pendingEnableItem = null
                        vm.showMessage("Shizuku 版本过低，请升级 Shizuku")
                    }
                    runCatching { Shizuku.shouldShowRequestPermissionRationale() }
                        .getOrDefault(true) -> {
                        openShizukuManager()
                    }
                    else -> runCatching {
                        Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
                        vm.showMessage("请在 Shizuku 弹窗中允许本应用")
                    }.onFailure {
                        if (pendingEnableItem == CollectItem.HEART_RATE) pendingEnableItem = null
                        val message = it.message ?: it.javaClass.simpleName
                        vm.showMessage("请求 Shizuku 授权失败：$message")
                    }
                }
                Unit
            }
            val requestLocation = {
                runtimeLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
                Unit
            }
            val requestPhone = {
                runtimeLauncher.launch(arrayOf(Manifest.permission.READ_PHONE_STATE))
                Unit
            }
            val requestBluetooth = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runtimeLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
                } else {
                    vm.showMessage("当前系统无需蓝牙运行时权限")
                }
                Unit
            }

            val tryEnableItem: (CollectItem) -> Boolean = { item ->
                when (item) {
                    CollectItem.NETWORK -> if (Permissions.hasPhoneState(context)) true else {
                        pendingEnableItem = item
                        vm.showMessage("需先授权电话状态权限")
                        requestPhone()
                        false
                    }
                    CollectItem.LOCATION -> when {
                        !Permissions.hasPreciseLocation(context) -> {
                            pendingEnableItem = item
                            vm.showMessage("需先授权精确位置权限（GPS）")
                            requestLocation()
                            false
                        }
                        !Permissions.hasBackgroundLocation(context) -> {
                            pendingEnableItem = item
                            vm.showMessage("需将位置权限设为「始终允许」")
                            openBackgroundLocation()
                            false
                        }
                        else -> true
                    }
                    CollectItem.EARPHONE -> if (Permissions.hasBluetoothConnect(context)) {
                        true
                    } else {
                        pendingEnableItem = item
                        vm.showMessage("需先授权蓝牙连接权限")
                        requestBluetooth()
                        false
                    }
                    CollectItem.MEDIA -> if (Permissions.hasNotificationAccess(context)) true else {
                        pendingEnableItem = item
                        vm.showMessage("需先开启通知使用权")
                        openNotificationAccess()
                        false
                    }
                    CollectItem.HEART_RATE -> if (Permissions.isShizukuReady()) true else {
                        pendingEnableItem = item
                        requestShizuku()
                        false
                    }
                    else -> true
                }
            }
            val onItemToggle: (CollectItem, Boolean) -> Unit = { item, enabled ->
                if (!enabled) {
                    if (pendingEnableItem == item) pendingEnableItem = null
                    vm.setItemEnabled(item, false)
                } else {
                    pendingEnableItem = null
                    if (tryEnableItem(item)) {
                        vm.setItemEnabled(item, true)
                    }
                }
            }
            val onAutoToggle: (Boolean) -> Unit = { enabled ->
                if (!enabled) {
                    vm.setAutoCollectEnabled(false)
                } else {
                    val missing = missingPermissionHints(config, permissions).toMutableList()
                    if (!permissions.exactAlarm && "精确闹钟" !in missing) missing += "精确闹钟"
                    if (missing.isNotEmpty()) {
                        vm.showMessage("请先完成授权：${missing.joinToString("、")}")
                    } else {
                        vm.setAutoCollectEnabled(true)
                    }
                }
            }

            val onHideLauncherIconChange: (Boolean) -> Unit = { hidden ->
                vm.setHideLauncherIcon(hidden)
                if (hidden) {
                    QuickTileHelper.requestAddTile(this@MainActivity)
                }
            }
            val onAddQuickTile = { QuickTileHelper.requestAddTile(this@MainActivity) }

            PhoneStatusTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalWashBackdrop provides washBackdrop) {
                    WashCanvas {
                        if (showLicense) {
                            LicenseScreen(
                                onBack = { showLicense = false },
                                onOpenUrl = openExternalUrl
                            )
                        } else if (showQuietHours) {
                            QuietHoursScreen(
                                quietConfig = config.quietConfig,
                                onSave = vm::saveQuietConfig,
                                onBack = { showQuietHours = false }
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    AnimatedContent(
                                        targetState = tab,
                                        transitionSpec = {
                                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                        },
                                        label = "main_tab"
                                    ) { current ->
                                        when (current) {
                                            MainTab.DASHBOARD -> DashboardScreen(
                                                config = config,
                                                previews = previews,
                                                previewIssues = previewIssues,
                                                permissions = permissions,
                                                history = history,
                                                nextAlarmAt = nextAlarmAt,
                                                busy = busy,
                                                refreshing = refreshing,
                                                onAutoToggle = onAutoToggle,
                                                onItemToggle = onItemToggle,
                                                onUploadNow = vm::uploadNow,
                                                onRefresh = {
                                                    vm.refreshSystemState()
                                                    vm.refreshRuntimeInfo()
                                                    vm.refreshPreview()
                                                    vm.showMessage("正在刷新采集预览…")
                                                },
                                                onCycleTheme = vm::cycleThemeMode,
                                                onOpenPermissions = { focus ->
                                                    settingsFocus = focus
                                                    tab = MainTab.SETTINGS
                                                },
                                                onOpenLogs = { tab = MainTab.LOGS }
                                            )
                                            MainTab.LOGS -> LogsScreen(
                                                history = history,
                                                selectedLog = selectedLog,
                                                onSelectLog = { selectedLog = it },
                                                onClearLogs = vm::clearLogs
                                            )
                                            MainTab.RUNTIME -> RuntimeScreen(
                                                runtimeFlow = vm.runtime,
                                                wakeup = wakeup,
                                                nextAlarmAt = nextAlarmAt,
                                                onRefresh = vm::refreshRuntimeInfo,
                                                onReleaseMemory = vm::releaseMemory
                                            )
                                            MainTab.SETTINGS -> SettingsScreen(
                                                config = config,
                                                permissions = permissions,
                                                updateState = updateState,
                                                listState = settingsListState,
                                                focusPermission = settingsFocus,
                                                onFocusPermissionConsumed = { settingsFocus = null },
                                                onSaveUploadSettings = vm::saveUploadSettings,
                                                onCheckUpdate = vm::checkForUpdate,
                                                onOpenUrl = openExternalUrl,
                                                onOpenLicense = { showLicense = true },
                                                onHideRecentsChange = vm::setHideFromRecents,
                                                onHideLauncherIconChange = onHideLauncherIconChange,
                                                onAddQuickTile = onAddQuickTile,
                                                onLockScreenUploadOnceChange =
                                                    vm::setLockScreenUploadOnce,
                                                onThemeModeChange = vm::setThemeMode,
                                                onOpenQuietHours = { showQuietHours = true },
                                                onOpenAutoStartSettings = openAutoStart,
                                                onRequestLocationPermissions = requestLocation,
                                                onRequestPhonePermission = requestPhone,
                                                onRequestBluetoothPermission = requestBluetooth,
                                                onOpenNotificationAccess = openNotificationAccess,
                                                onRequestShizuku = requestShizuku,
                                                onOpenBackgroundLocationSettings =
                                                    openBackgroundLocation,
                                                onOpenExactAlarmSettings = openExactAlarm,
                                                onRequestIgnoreBatteryOptimization =
                                                    requestIgnoreBattery
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                ) {
                                    BottomNav(selected = tab, onSelect = { tab = it })
                                }
                                selectedLog?.let { log ->
                                    LogDetailOverlay(
                                        log = log,
                                        onDismiss = { selectedLog = null }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        super.onDestroy()
    }

    /**
     * 判断采集项当前是否具备开启条件
     * @param item 采集项
     * @returns 是否已具备所需权限
     */
    private fun isItemReady(item: CollectItem): Boolean = when (item) {
        CollectItem.NETWORK -> Permissions.hasPhoneState(this)
        CollectItem.LOCATION -> Permissions.hasPreciseLocation(this) &&
            Permissions.hasBackgroundLocation(this)
        CollectItem.EARPHONE -> Permissions.hasBluetoothConnect(this)
        CollectItem.MEDIA -> Permissions.hasNotificationAccess(this)
        CollectItem.HEART_RATE -> Permissions.isShizukuReady()
        else -> true
    }

    /**
     * 若等待授权的采集项权限已齐全则自动开启
     */
    private fun autoEnablePendingItem() {
        val item = pendingEnableItem ?: return
        if (!isItemReady(item)) return
        pendingEnableItem = null
        vm.setItemEnabled(item, true)
        vm.showMessage("已授权并开启：${item.title}")
    }

    /**
     * 权限在系统设置中被撤销后自动关闭对应采集项
     * 心率仅在 Shizuku 正在运行但授权失效时关闭，服务未启动时保留配置
     */
    private fun autoDisableRevokedItems() {
        val disabled = mutableListOf<CollectItem>()
        AppGraph.configStore.state.value.enabledItems.forEach { item ->
            val revoked = when (item) {
                CollectItem.HEART_RATE ->
                    Permissions.isShizukuRunning() && !Permissions.isShizukuReady()
                CollectItem.NETWORK, CollectItem.LOCATION,
                CollectItem.EARPHONE, CollectItem.MEDIA -> !isItemReady(item)
                else -> false
            }
            if (revoked) disabled += item
        }
        if (disabled.isEmpty()) return
        disabled.forEach { vm.setItemEnabled(it, false) }
        vm.showMessage("权限已失效，已关闭：${disabled.joinToString("、") { it.title }}")
    }

    /**
     * 动态应用“最近任务隐藏”设置
     * @param hidden 是否隐藏
     */
    private fun applyHideFromRecents(hidden: Boolean) {
        val manager = getSystemService(ActivityManager::class.java) ?: return
        manager.appTasks.forEach { task ->
            runCatching { task.setExcludeFromRecents(hidden) }
        }
    }

    private companion object {
        const val SHIZUKU_PERMISSION_REQUEST_CODE = 101
    }
}
