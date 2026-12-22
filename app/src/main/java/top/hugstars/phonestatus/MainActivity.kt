package top.hugstars.phonestatus

import android.Manifest
import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.Intent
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.view.WindowCompat
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import top.hugstars.phonestatus.config.CollectItem
import top.hugstars.phonestatus.collect.Permissions
import top.hugstars.phonestatus.config.AppConfig
import top.hugstars.phonestatus.config.ThemeMode
import top.hugstars.phonestatus.ui.BottomNav
import top.hugstars.phonestatus.ui.DashboardScreen
import top.hugstars.phonestatus.ui.LocalWashBackdrop
import top.hugstars.phonestatus.ui.LogsScreen
import top.hugstars.phonestatus.ui.MainTab
import top.hugstars.phonestatus.ui.PhoneStatusTheme
import top.hugstars.phonestatus.ui.RuntimeScreen
import top.hugstars.phonestatus.ui.SettingsScreen
import top.hugstars.phonestatus.ui.WashBackdropState
import top.hugstars.phonestatus.ui.WashCanvas

/**
 * 单 Activity + Compose 入口
 */
class MainActivity : ComponentActivity() {
    private val vm: StatusViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        applyHideFromRecents(AppGraph.configStore.state.value.hideFromRecents)
        setContent {
            val config by vm.config.collectAsStateWithLifecycle()
            val history by vm.history.collectAsStateWithLifecycle()
            val wakeup by vm.wakeup.collectAsStateWithLifecycle()
            val runtime by vm.runtime.collectAsStateWithLifecycle()
            val permissions by vm.permissions.collectAsStateWithLifecycle()
            val previews by vm.previews.collectAsStateWithLifecycle()
            val previewIssues by vm.previewIssues.collectAsStateWithLifecycle()
            val refreshing by vm.refreshing.collectAsStateWithLifecycle()
            val busy by vm.busy.collectAsStateWithLifecycle()
            val nextAlarmAt by vm.nextAlarmAt.collectAsStateWithLifecycle()
            var tab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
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

            val runtimeLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                vm.refreshSystemState()
                vm.refreshPreview()
                vm.showMessage("权限状态已更新")
            }
            val healthLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = PermissionController.createRequestPermissionResultContract()
            ) { granted ->
                vm.refreshSystemState()
                vm.refreshPreview()
                val heartRead = HealthPermission.getReadPermission(HeartRateRecord::class)
                val restingRead = HealthPermission.getReadPermission(RestingHeartRateRecord::class)
                val heartGranted = granted.contains(heartRead) || granted.contains(restingRead)
                val backgroundGranted = !permissions.healthConnectBackgroundSupported ||
                    granted.contains(HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND)
                when {
                    !heartGranted -> vm.showMessage("未授权心率读取")
                    backgroundGranted -> vm.showMessage("Health Connect 心率与后台读取权限已更新")
                    else -> vm.showMessage("已授权心率，后台读取权限未开启")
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

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, config.hideFromRecents) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        vm.refreshSystemState()
                        vm.refreshPreview()
                        vm.refreshRuntimeInfo()
                        applyHideFromRecents(config.hideFromRecents)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
            val requestHealth = {
                val available = runCatching {
                    HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
                }.getOrDefault(false)
                if (!available) {
                    vm.showMessage("当前设备未启用 Health Connect")
                } else {
                    val permissionSet = buildSet {
                        add(HealthPermission.getReadPermission(HeartRateRecord::class))
                        add(HealthPermission.getReadPermission(RestingHeartRateRecord::class))
                        if (permissions.healthConnectBackgroundSupported) {
                            add(HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND)
                        }
                        if (permissions.healthConnectHistorySupported) {
                            add(HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY)
                        }
                    }
                    healthLauncher.launch(permissionSet)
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

            val onItemToggle: (CollectItem, Boolean) -> Unit = { item, enabled ->
                vm.setItemEnabled(item, enabled)
                if (enabled) {
                    when (item) {
                        CollectItem.NETWORK -> if (!Permissions.hasPhoneState(context)) requestPhone()
                        CollectItem.LOCATION -> {
                            if (!Permissions.hasForegroundLocation(context)) {
                                requestLocation()
                            } else if (!Permissions.hasBackgroundLocation(context)) {
                                vm.showMessage("后台定位未开启，后台定时采集需要在权限中心授权")
                            }
                        }
                        CollectItem.EARPHONE -> if (!Permissions.hasBluetoothConnect(context)) requestBluetooth()
                        CollectItem.MEDIA -> if (!Permissions.hasNotificationAccess(context)) {
                            openNotificationAccess()
                            vm.showMessage("请开启手机状态探测的通知使用权")
                        }
                        CollectItem.HEART_RATE -> requestHealth()
                        else -> Unit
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
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier.fillMaxSize()
                            ) {
                                AnimatedContent(
                                    targetState = tab,
                                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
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
                                            onAutoToggle = vm::setAutoCollectEnabled,
                                            onItemToggle = onItemToggle,
                                            onUploadNow = vm::uploadNow,
                                            onRefresh = {
                                                vm.refreshSystemState()
                                                vm.refreshRuntimeInfo()
                                                vm.refreshPreview()
                                                vm.showMessage("正在刷新采集预览…")
                                            },
                                            onCycleTheme = vm::cycleThemeMode,
                                            onOpenPermissions = { tab = MainTab.SETTINGS },
                                            onOpenLogs = { tab = MainTab.LOGS }
                                        )
                                        MainTab.LOGS -> LogsScreen(
                                            history = history,
                                            onClearLogs = vm::clearLogs
                                        )
                                        MainTab.RUNTIME -> RuntimeScreen(
                                            runtime = runtime,
                                            wakeup = wakeup,
                                            nextAlarmAt = nextAlarmAt,
                                            onRefresh = vm::refreshRuntimeInfo,
                                            onReleaseMemory = vm::releaseMemory
                                        )
                                        MainTab.SETTINGS -> SettingsScreen(
                                            config = config,
                                            permissions = permissions,
                                            nextAlarmAt = nextAlarmAt,
                                            onSaveUploadSettings = vm::saveUploadSettings,
                                            onHideRecentsChange = vm::setHideFromRecents,
                                            onHideLauncherIconChange = onHideLauncherIconChange,
                                            onAddQuickTile = onAddQuickTile,
                                            onLockScreenUploadOnceChange = vm::setLockScreenUploadOnce,
                                            onThemeModeChange = vm::setThemeMode,
                                            onRequestLocationPermissions = requestLocation,
                                            onRequestPhonePermission = requestPhone,
                                            onRequestBluetoothPermission = requestBluetooth,
                                            onOpenNotificationAccess = openNotificationAccess,
                                            onRequestHealthConnect = requestHealth,
                                            onOpenBackgroundLocationSettings = openBackgroundLocation,
                                            onOpenExactAlarmSettings = openExactAlarm,
                                            onRequestIgnoreBatteryOptimization = requestIgnoreBattery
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
                        }
                    }
                }
            }
        }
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
}
