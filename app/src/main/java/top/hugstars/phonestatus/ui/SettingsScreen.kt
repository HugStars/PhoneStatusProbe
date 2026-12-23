package top.hugstars.phonestatus.ui

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import top.hugstars.phonestatus.BuildConfig
import top.hugstars.phonestatus.R
import top.hugstars.phonestatus.collect.PermissionState
import top.hugstars.phonestatus.config.AppConfig
import top.hugstars.phonestatus.config.ThemeMode
import top.hugstars.phonestatus.net.UpdateState

/**
 * 设置页：外观、上传接口、后台行为、权限中心与关于
 */
@Composable
fun SettingsScreen(
    config: AppConfig,
    permissions: PermissionState,
    updateState: UpdateState,
    listState: LazyListState,
    focusPermission: String?,
    onFocusPermissionConsumed: () -> Unit,
    onSaveUploadSettings: (endpoint: String, interval: String, timeout: String, source: String) -> String?,
    onCheckUpdate: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenLicense: () -> Unit,
    onHideRecentsChange: (Boolean) -> Unit,
    onHideLauncherIconChange: (Boolean) -> Unit,
    onAddQuickTile: () -> Unit,
    onLockScreenUploadOnceChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onOpenQuietHours: () -> Unit,
    onOpenAutoStartSettings: () -> Unit,
    onRequestLocationPermissions: () -> Unit,
    onRequestPhonePermission: () -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestShizuku: () -> Unit,
    onOpenBackgroundLocationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onRequestIgnoreBatteryOptimization: () -> Unit
) {
    var confirmHideLauncherIcon by remember { mutableStateOf(false) }
    LaunchedEffect(focusPermission) {
        if (!focusPermission.isNullOrBlank()) {
            delay(180L)
            // 先滚动到权限中心卡片，使其进入组合后再定位具体权限行
            listState.scrollToItem(7)
        }
    }
    WashPageScaffold(
        title = "设置"
    ) { topPadding ->
        LazyColumn(
            state = listState,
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
                    onHideRecentsChange = onHideRecentsChange,
                    onHideLauncherIconChange = onHideLauncherIconChange,
                    onAddQuickTile = onAddQuickTile,
                    onLockScreenUploadOnceChange = onLockScreenUploadOnceChange,
                    onOpenQuietHours = onOpenQuietHours,
                    onOpenAutoStartSettings = onOpenAutoStartSettings,
                    autoStartSupported = permissions.autoStartSupported,
                    autoStartEnabled = permissions.autoStartEnabled,
                    onRequestHideLauncherConfirm = { confirmHideLauncherIcon = true }
                )
            }
            item { SectionHeader(title = "权限中心") }
            item {
                PermissionsCard(
                    permissions = permissions,
                    focusPermission = focusPermission,
                    onFocusPermissionConsumed = onFocusPermissionConsumed,
                    onRequestLocationPermissions = onRequestLocationPermissions,
                    onRequestPhonePermission = onRequestPhonePermission,
                    onRequestBluetoothPermission = onRequestBluetoothPermission,
                    onOpenNotificationAccess = onOpenNotificationAccess,
                    onRequestShizuku = onRequestShizuku,
                    onOpenBackgroundLocationSettings = onOpenBackgroundLocationSettings,
                    onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                    onRequestIgnoreBatteryOptimization = onRequestIgnoreBatteryOptimization
                )
            }
            item { SectionHeader(title = "关于") }
            item {
                AboutCard(
                    updateState = updateState,
                    onCheckUpdate = onCheckUpdate,
                    onOpenUrl = onOpenUrl,
                    onOpenLicense = onOpenLicense
                )
            }
        }
    }

    if (confirmHideLauncherIcon) {
        WashDialog(
            title = "隐藏桌面图标？",
            message = "隐藏后桌面图标会消失，可通过控制中心「手机状态探测」磁贴进入。\n\n" +
                "adb 恢复：\n" +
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
    onHideRecentsChange: (Boolean) -> Unit,
    onHideLauncherIconChange: (Boolean) -> Unit,
    onAddQuickTile: () -> Unit,
    onLockScreenUploadOnceChange: (Boolean) -> Unit,
    onOpenQuietHours: () -> Unit,
    onOpenAutoStartSettings: () -> Unit,
    autoStartSupported: Boolean,
    autoStartEnabled: Boolean,
    onRequestHideLauncherConfirm: () -> Unit
) {
    val colors = LocalAppColors.current
    WashCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
    ) {
        SettingActionRow(
            icon = Icons.Outlined.Schedule,
            tint = colors.accentText,
            title = "静默时段",
            detail = "按时段关闭全部或指定采集项",
            actionLabel = "配置",
            onAction = onOpenQuietHours
        )
        WashDivider()
        SettingSwitchRow(
            icon = Icons.Outlined.PhoneAndroid,
            tint = colors.accentText,
            title = "在最近任务中隐藏",
            checked = config.hideFromRecents,
            onCheckedChange = onHideRecentsChange
        )
        WashDivider()
        SettingSwitchRow(
            icon = Icons.Outlined.VisibilityOff,
            tint = colors.helpText,
            title = "隐藏桌面图标",
            detail = "通过快捷设置磁贴进入",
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
            detail = "息屏期间仅上传一次，亮屏恢复",
            checked = config.lockScreenUploadOnce,
            onCheckedChange = onLockScreenUploadOnceChange
        )
        WashDivider()
        SettingActionRow(
            icon = Icons.Outlined.Widgets,
            tint = colors.accentText,
            title = "快捷设置磁贴",
            detail = "控制中心一键入口",
            actionLabel = "添加",
            onAction = onAddQuickTile
        )
        WashDivider()
        SettingSwitchRow(
            icon = Icons.Outlined.Autorenew,
            tint = colors.accentText,
            title = "自启动",
            detail = when {
                !autoStartSupported -> "当前系统无法自动检测，点击打开系统设置"
                autoStartEnabled -> "已允许系统后台唤醒定时采集"
                else -> "未开启，点击前往自启动管理开启"
            },
            checked = autoStartEnabled,
            onCheckedChange = { onOpenAutoStartSettings() }
        )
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
    detail: String = "",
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
            if (detail.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = detail,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        WashSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PermissionsCard(
    permissions: PermissionState,
    focusPermission: String?,
    onFocusPermissionConsumed: () -> Unit,
    onRequestLocationPermissions: () -> Unit,
    onRequestPhonePermission: () -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestShizuku: () -> Unit,
    onOpenBackgroundLocationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onRequestIgnoreBatteryOptimization: () -> Unit
) {
    val requesters = remember {
        listOf(
            "precise_location", "background_location", "phone", "bluetooth",
            "notification", "shizuku", "exact_alarm", "battery_optimization"
        ).associateWith { BringIntoViewRequester() }
    }
    LaunchedEffect(focusPermission) {
        val key = focusPermission ?: return@LaunchedEffect
        delay(260L)
        requesters[key]?.bringIntoView()
        delay(280L)
        onFocusPermissionConsumed()
    }
    WashCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
    ) {
        PermissionRow(
            icon = Icons.Outlined.LocationOn,
            title = "精确位置",
            detail = "读取 GPS / 网络定位，需授权精确位置权限",
            granted = permissions.preciseLocation,
            actionLabel = "授权",
            onAction = onRequestLocationPermissions,
            modifier = Modifier.bringIntoViewRequester(
                requesters.getValue("precise_location")
            )
        )
        WashDivider()
        PermissionRow(
            icon = Icons.Outlined.MyLocation,
            title = "后台定位",
            detail = "后台定时采集需设为「始终允许」",
            granted = permissions.backgroundLocation,
            actionLabel = "去设置",
            onAction = onOpenBackgroundLocationSettings,
            modifier = Modifier.bringIntoViewRequester(
                requesters.getValue("background_location")
            )
        )
        WashDivider()
        PermissionRow(
            icon = Icons.Outlined.PhoneAndroid,
            title = "电话状态",
            detail = "识别 5G / 4G 等移动网络类型与运营商",
            granted = permissions.phoneState,
            actionLabel = "授权",
            onAction = onRequestPhonePermission,
            modifier = Modifier.bringIntoViewRequester(requesters.getValue("phone"))
        )
        WashDivider()
        PermissionRow(
            icon = Icons.Outlined.Bluetooth,
            title = "蓝牙连接",
            detail = "读取已连接耳机的名称与电量",
            granted = permissions.bluetoothConnect,
            actionLabel = "授权",
            onAction = onRequestBluetoothPermission,
            modifier = Modifier.bringIntoViewRequester(requesters.getValue("bluetooth"))
        )
        WashDivider()
        PermissionRow(
            icon = Icons.Outlined.Notifications,
            title = "通知使用权",
            detail = "读取当前媒体播放状态",
            granted = permissions.mediaAccess,
            actionLabel = "去开启",
            onAction = onOpenNotificationAccess,
            modifier = Modifier.bringIntoViewRequester(requesters.getValue("notification"))
        )
        WashDivider()
        PermissionRow(
            icon = Icons.Outlined.FavoriteBorder,
            title = "Shizuku 授权",
            detail = when {
                !permissions.shizukuRunning -> "请先启动 Shizuku"
                !permissions.shizukuPermission -> "授权后读取小米运动健康心率"
                else -> "读取小米运动健康本地心率"
            },
            granted = permissions.shizukuPermission,
            actionLabel = if (permissions.shizukuRunning) "授权" else "未运行",
            actionEnabled = permissions.shizukuRunning,
            onAction = onRequestShizuku,
            modifier = Modifier.bringIntoViewRequester(requesters.getValue("shizuku"))
        )
        WashDivider()
        PermissionRow(
            icon = Icons.Outlined.Alarm,
            title = "精确闹钟",
            detail = "保证定时任务按时触发",
            granted = permissions.exactAlarm,
            actionLabel = "去开启",
            onAction = onOpenExactAlarmSettings,
            modifier = Modifier.bringIntoViewRequester(requesters.getValue("exact_alarm"))
        )
        WashDivider()
        PermissionRow(
            icon = Icons.Outlined.BatteryChargingFull,
            title = "忽略电池优化",
            detail = "减少后台被系统限制",
            granted = permissions.ignoreBatteryOptimization,
            actionLabel = "去设置",
            onAction = onRequestIgnoreBatteryOptimization,
            modifier = Modifier.bringIntoViewRequester(
                requesters.getValue("battery_optimization")
            )
        )
    }
}

/**
 * 权限行：标题旁显示授权状态，未授权时右侧提供操作按钮
 * @param icon 图标
 * @param title 权限名称
 * @param detail 权限说明
 * @param granted 是否已授权
 * @param actionLabel 操作按钮文案
 * @param onAction 操作回调
 * @param actionEnabled 按钮是否可用
 * @param modifier 外层修饰
 */
@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    detail: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    actionEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val tint = if (granted) colors.successText else colors.warningText
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon = icon, tint = tint, size = 36.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(6.dp))
                StatusPill(
                    text = if (granted) "已授权" else "未授权",
                    color = tint,
                    showDot = true
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = detail,
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
        if (!granted) {
            Spacer(Modifier.width(8.dp))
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

/**
 * 关于卡片：作者、开源地址、许可、数据来源与隐私说明
 * @param updateState 更新检查状态
 * @param onCheckUpdate 点击检查更新图标按钮
 * @param onOpenUrl 使用浏览器打开链接
 * @param onOpenLicense 打开开源许可证页面
 */
@Composable
private fun AboutCard(
    updateState: UpdateState,
    onCheckUpdate: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenLicense: () -> Unit
) {
    val colors = LocalAppColors.current
    val repositoryUrl = "https://github.com/HugStars/PhoneStatusProbe"
    val authorUrl = "https://hugstars.top"
    WashCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 14.dp, top = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
                    text = "版本 ${BuildConfig.VERSION_NAME}",
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            WashIconButton(
                icon = Icons.Outlined.Refresh,
                contentDescription = "检查更新",
                onClick = onCheckUpdate,
                loading = updateState is UpdateState.Checking
            )
        }
        if (updateState !is UpdateState.Idle) {
            Spacer(Modifier.height(10.dp))
            Column(Modifier.padding(horizontal = 18.dp)) {
                UpdateStatusBlock(updateState = updateState, onOpenUrl = onOpenUrl)
            }
        }
        Spacer(Modifier.height(14.dp))
        WashDivider(Modifier.padding(horizontal = 18.dp))
        Spacer(Modifier.height(10.dp))
        KeyValueRow(
            label = "作者",
            value = "HugStars",
            valueColor = colors.accentText,
            onClick = { onOpenUrl(authorUrl) },
            horizontalPadding = 18.dp
        )
        KeyValueRow(
            label = "开源地址",
            value = repositoryUrl,
            valueColor = colors.accentText,
            onClick = { onOpenUrl(repositoryUrl) },
            breakAll = true,
            horizontalPadding = 18.dp
        )
        KeyValueRow(
            "开源协议",
            "MITNC-1.0（MIT + NO CLAUDE License）",
            horizontalPadding = 18.dp
        )
        KeyValueRow(
            label = "开源许可证",
            value = "查看 MITNC-1.0 与第三方组件许可",
            valueColor = colors.accentText,
            onClick = onOpenLicense,
            horizontalPadding = 18.dp
        )
        KeyValueRow(
            "数据来源",
            "手机系统 API、本机小米运动健康 Provider（Shizuku）",
            horizontalPadding = 18.dp
        )
        KeyValueRow(
            "采集项",
            "手机电量、网络状态、位置信息、音量与勿扰、耳机状态、媒体播放、手表电量、心率（仅开启项）",
            horizontalPadding = 18.dp
        )
        KeyValueRow(
            "隐私说明",
            "关闭项不采集、不上传；数据仅发送到你配置的上传地址",
            horizontalPadding = 18.dp
        )
        Spacer(Modifier.height(12.dp))
    }
}
