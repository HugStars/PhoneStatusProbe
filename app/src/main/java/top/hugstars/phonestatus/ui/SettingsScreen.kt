package top.hugstars.phonestatus.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.hugstars.phonestatus.BuildConfig
import top.hugstars.phonestatus.R
import top.hugstars.phonestatus.collect.PermissionState
import top.hugstars.phonestatus.config.AppConfig
import top.hugstars.phonestatus.config.ThemeMode

/**
 * 设置页：外观、上传接口、后台行为、权限中心与关于
 */
@Composable
fun SettingsScreen(
    config: AppConfig,
    permissions: PermissionState,
    nextAlarmAt: Long,
    onSaveUploadSettings: (endpoint: String, interval: String, timeout: String, source: String) -> String?,
    onHideRecentsChange: (Boolean) -> Unit,
    onHideLauncherIconChange: (Boolean) -> Unit,
    onAddQuickTile: () -> Unit,
    onLockScreenUploadOnceChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onRequestLocationPermissions: () -> Unit,
    onRequestPhonePermission: () -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestHealthConnect: () -> Unit,
    onOpenBackgroundLocationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onRequestIgnoreBatteryOptimization: () -> Unit
) {
    var confirmHideLauncherIcon by remember { mutableStateOf(false) }
    WashPageScaffold(
        title = "设置",
        subtitle = "外观、上传接口、后台调度与权限管理"
    ) { topPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = topPadding,
                bottom = 132.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { SectionHeader(title = "外观") }
            item { AppearanceCard(selected = config.themeMode, onSelect = onThemeModeChange) }
            item { SectionHeader(title = "上传接口与调度") }
            item { UploadSettingsCard(config = config, onSave = onSaveUploadSettings) }
            item { SectionHeader(title = "运行方式") }
            item {
                RunSettingsCard(
                    config = config,
                    nextAlarmAt = nextAlarmAt,
                    onHideRecentsChange = onHideRecentsChange,
                    onHideLauncherIconChange = onHideLauncherIconChange,
                    onAddQuickTile = onAddQuickTile,
                    onLockScreenUploadOnceChange = onLockScreenUploadOnceChange,
                    onRequestHideLauncherConfirm = { confirmHideLauncherIcon = true }
                )
            }
            item { SectionHeader(title = "权限中心", subtitle = "只在使用对应采集项时需要") }
            item {
                PermissionsCard(
                    permissions = permissions,
                    onRequestLocationPermissions = onRequestLocationPermissions,
                    onRequestPhonePermission = onRequestPhonePermission,
                    onRequestBluetoothPermission = onRequestBluetoothPermission,
                    onOpenNotificationAccess = onOpenNotificationAccess,
                    onRequestHealthConnect = onRequestHealthConnect,
                    onOpenBackgroundLocationSettings = onOpenBackgroundLocationSettings,
                    onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                    onRequestIgnoreBatteryOptimization = onRequestIgnoreBatteryOptimization
                )
            }
            item { SectionHeader(title = "关于") }
            item { AboutCard() }
        }
    }

    if (confirmHideLauncherIcon) {
        WashDialog(
            title = "隐藏桌面图标？",
            message = "隐藏后桌面启动器中的手机状态探测图标会消失。\n\n" +
                "隐藏时会引导在控制中心添加「手机状态探测」磁贴，之后可从控制中心一键进入；" +
                "也可以在设置 → 运行方式中手动添加磁贴。\n\n" +
                "若未添加磁贴，也可用 adb 恢复桌面图标：\n" +
                "adb shell pm enable top.hugstars.phonestatus/.LauncherAlias",
            confirmLabel = "隐藏图标",
            confirmVariant = WashButtonVariant.DANGER,
            onConfirm = {
                confirmHideLauncherIcon = false
                onHideLauncherIconChange(true)
            },
            onDismiss = { confirmHideLauncherIcon = false }
        )
    }
}

@Composable
private fun AppearanceCard(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val colors = LocalAppColors.current
    WashCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Text(
            text = "主题模式",
            color = colors.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "跟随系统会随设备深色模式自动切换",
            color = colors.textSecondary,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(12.dp))
        WashSlidingTabs(
            options = ThemeMode.values().map {
                WashTabOption(label = it.label, icon = themeModeIcon(it))
            },
            selectedIndex = selected.ordinal,
            onSelect = { onSelect(ThemeMode.values()[it]) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun UploadSettingsCard(
    config: AppConfig,
    onSave: (String, String, String, String) -> String?
) {
    val colors = LocalAppColors.current
    var endpoint by remember(config.endpointUrl) { mutableStateOf(config.endpointUrl) }
    var interval by remember(config.intervalMinutes) { mutableStateOf(config.intervalMinutes.toString()) }
    var timeout by remember(config.timeoutSeconds) { mutableStateOf(config.timeoutSeconds.toString()) }
    var source by remember(config.source) { mutableStateOf(config.source) }
    var error by remember { mutableStateOf<String?>(null) }
    WashCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        WashFieldLabel("上传地址")
        Spacer(Modifier.height(6.dp))
        WashInput(
            value = endpoint,
            onValueChange = {
                endpoint = it
                error = null
            },
            placeholder = "https://example.com/api/status_callback",
            singleLine = false,
            maxLines = 3,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                WashFieldLabel("间隔（分钟）")
                Spacer(Modifier.height(6.dp))
                WashInput(
                    value = interval,
                    onValueChange = {
                        interval = it.filter { ch -> ch.isDigit() }.take(4)
                        error = null
                    },
                    placeholder = "5",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
            Column(Modifier.weight(1f)) {
                WashFieldLabel("超时（秒）")
                Spacer(Modifier.height(6.dp))
                WashInput(
                    value = timeout,
                    onValueChange = {
                        timeout = it.filter { ch -> ch.isDigit() }.take(3)
                        error = null
                    },
                    placeholder = "10",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(5, 15, 30, 60).forEach { preset ->
                WashChip(
                    text = "每 $preset 分钟",
                    selected = interval == preset.toString(),
                    onClick = {
                        interval = preset.toString()
                        error = null
                    },
                    compact = true
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        WashFieldLabel("来源标识（source）")
        Spacer(Modifier.height(6.dp))
        WashInput(
            value = source,
            onValueChange = {
                source = it.take(24)
                error = null
            },
            placeholder = "phone"
        )
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = error ?: "",
                color = colors.dangerText,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
        Spacer(Modifier.height(14.dp))
        WashButton(
            text = "保存上传设置",
            onClick = { error = onSave(endpoint, interval, timeout, source) },
            modifier = Modifier.fillMaxWidth(),
            variant = WashButtonVariant.PRIMARY,
            icon = Icons.Outlined.Save
        )
    }
}

@Composable
private fun RunSettingsCard(
    config: AppConfig,
    nextAlarmAt: Long,
    onHideRecentsChange: (Boolean) -> Unit,
    onHideLauncherIconChange: (Boolean) -> Unit,
    onAddQuickTile: () -> Unit,
    onLockScreenUploadOnceChange: (Boolean) -> Unit,
    onRequestHideLauncherConfirm: () -> Unit
) {
    val colors = LocalAppColors.current
    WashCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
    ) {
        SettingSwitchRow(
            icon = Icons.Outlined.PhoneAndroid,
            tint = colors.accentText,
            title = "在最近任务中隐藏",
            detail = "开启后不会出现在多任务切换列表",
            checked = config.hideFromRecents,
            onCheckedChange = onHideRecentsChange
        )
        WashDivider()
        SettingSwitchRow(
            icon = Icons.Outlined.VisibilityOff,
            tint = colors.helpText,
            title = "隐藏桌面图标",
            detail = "隐藏后可通过快捷设置磁贴进入",
            checked = config.hideLauncherIcon,
            onCheckedChange = { checked ->
                if (checked) {
                    onRequestHideLauncherConfirm()
                } else {
                    onHideLauncherIconChange(false)
                }
            }
        )
        WashDivider()
        SettingSwitchRow(
            icon = Icons.Outlined.Bedtime,
            tint = colors.accentText,
            title = "锁屏后仅上传一次",
            detail = "息屏后只执行一次定时上传，之后等待亮屏恢复；手动上传不受影响",
            checked = config.lockScreenUploadOnce,
            onCheckedChange = onLockScreenUploadOnceChange
        )
        WashDivider()
        SettingActionRow(
            icon = Icons.Outlined.Widgets,
            tint = colors.accentText,
            title = "快捷设置磁贴",
            detail = "在控制中心添加一键入口，桌面图标隐藏后也能进入",
            actionLabel = "添加",
            onAction = onAddQuickTile
        )
        WashDivider()
        Column(Modifier.padding(vertical = 12.dp)) {
            KeyValueRow("自动采集", if (config.isRunning) "运行中 · 每 ${config.intervalMinutes} 分钟" else "已暂停")
            KeyValueRow("下次触发", if (nextAlarmAt > 0L) formatTime(nextAlarmAt) else "未调度")
            Spacer(Modifier.height(4.dp))
            Text(
                text = "后台调度使用系统闹钟唤醒。关闭自动采集后仅保留手动上传；部分系统省电策略可能延迟非精确闹钟。",
                color = colors.textTertiary,
                fontSize = 11.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun SettingActionRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    detail: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon = icon, tint = tint, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = detail,
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
        Spacer(Modifier.width(8.dp))
        WashButton(
            text = actionLabel,
            onClick = onAction,
            variant = WashButtonVariant.LINE,
            size = WashButtonSize.SM
        )
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    detail: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon = icon, tint = tint, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = detail,
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
        Spacer(Modifier.width(8.dp))
        WashSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionsCard(
    permissions: PermissionState,
    onRequestLocationPermissions: () -> Unit,
    onRequestPhonePermission: () -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestHealthConnect: () -> Unit,
    onOpenBackgroundLocationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onRequestIgnoreBatteryOptimization: () -> Unit
) {
    WashCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
    ) {
        PermissionRow(
            icon = Icons.Outlined.LocationOn,
            title = "定位权限",
            detail = "读取最近一次已知位置（精细 / 粗略）",
            granted = permissions.foregroundLocation,
            actionLabel = "授权",
            onAction = onRequestLocationPermissions
        )
        WashDivider()
        PermissionRow(
            icon = Icons.Outlined.MyLocation,
            title = "后台定位",
            detail = "后台定时采集位置需设为「始终允许」",
            granted = permissions.backgroundLocation,
            actionLabel = "去设置",
            onAction = onOpenBackgroundLocationSettings
        )
        WashDivider()
        PermissionRow(
            icon = Icons.Outlined.PhoneAndroid,
            title = "电话状态",
            detail = "识别 5G / 4G 等移动网络类型与运营商",
            granted = permissions.phoneState,
            actionLabel = "授权",
            onAction = onRequestPhonePermission
        )
        WashDivider()
        PermissionRow(
            icon = Icons.Outlined.Bluetooth,
            title = "蓝牙连接",
            detail = "读取已连接耳机的名称与电量",
            granted = permissions.bluetoothConnect,
            actionLabel = "授权",
            onAction = onRequestBluetoothPermission
        )
        WashDivider()
        PermissionRow(
            icon = Icons.Outlined.Notifications,
            title = "通知使用权",
            detail = "通过媒体会话读取当前歌曲与播放状态",
            granted = permissions.mediaAccess,
            actionLabel = "去开启",
            onAction = onOpenNotificationAccess
        )
        WashDivider()
        PermissionRow(
            icon = Icons.Outlined.Favorite,
            title = "Health Connect 心率",
            detail = when {
                !permissions.healthConnectAvailable -> "设备未安装或未启用 Health Connect"
                !permissions.healthConnectPermission -> "需授权心率读取与后台读取，用于定时采集"
                else -> "读取最新心率记录，支持后台定时采集"
            },
            granted = permissions.healthConnectPermission,
            actionLabel = if (permissions.healthConnectAvailable) "授权" else "不可用",
            actionEnabled = permissions.healthConnectAvailable,
            onAction = onRequestHealthConnect
        )
        WashDivider()
        PermissionRow(
            icon = Icons.Outlined.Alarm,
            title = "精确闹钟",
            detail = "保证后台定时任务按设定间隔触发",
            granted = permissions.exactAlarm,
            actionLabel = "去开启",
            onAction = onOpenExactAlarmSettings
        )
        WashDivider()
        PermissionRow(
            icon = Icons.Outlined.BatteryChargingFull,
            title = "忽略电池优化",
            detail = "降低应用在后台被系统限制的概率",
            granted = permissions.ignoreBatteryOptimization,
            actionLabel = "去设置",
            onAction = onRequestIgnoreBatteryOptimization
        )
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    detail: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    actionEnabled: Boolean = true
) {
    val colors = LocalAppColors.current
    val tint = if (granted) colors.successText else colors.warningText
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon = icon, tint = tint, size = 36.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = detail,
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
        Spacer(Modifier.width(10.dp))
        if (granted) {
            StatusPill(text = "已授权", color = tint, showDot = true)
        } else {
            Column(horizontalAlignment = Alignment.End) {
                StatusPill(text = "未授权", color = tint, showDot = true)
                Spacer(Modifier.height(6.dp))
                WashButton(
                    text = actionLabel,
                    onClick = onAction,
                    variant = WashButtonVariant.LINE,
                    size = WashButtonSize.SM,
                    enabled = actionEnabled
                )
            }
        }
    }
}

@Composable
private fun AboutCard() {
    val colors = LocalAppColors.current
    val uriHandler = LocalUriHandler.current
    val repositoryUrl = "https://github.com/HugStars/PhoneStatusProbe"
    WashCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_background),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "手机状态探测",
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "版本 ${BuildConfig.VERSION_NAME} · 本地采集与上传",
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        WashDivider()
        Spacer(Modifier.height(10.dp))
        KeyValueRow(
            label = "开源地址",
            value = repositoryUrl,
            valueColor = colors.accentText,
            onClick = {
                runCatching { uriHandler.openUri(repositoryUrl) }
            }
        )
        KeyValueRow("开源协议", "MITNC-1.0（MIT + NO CLAUDE License）")
        KeyValueRow("数据来源", "手机系统 API、本机小米运动健康 Provider、Health Connect")
        KeyValueRow("界面风格", "WashUI（HugStars/WashUI）")
        KeyValueRow("隐私说明", "所有数据仅发送到你自己配置的上传地址；关闭的采集项不采集、不上传")
        Spacer(Modifier.height(4.dp))
        Text(
            text = "本项目为个人自托管数据采集工具，与小米、Redmi 官方无关。",
            color = colors.textTertiary,
            fontSize = 11.sp,
            lineHeight = 17.sp
        )
    }
}
