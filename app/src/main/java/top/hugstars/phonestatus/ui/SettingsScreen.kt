package top.hugstars.phonestatus.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

/**
 * 设置页：上传接口、后台行为、权限中心与关于
 */
@Composable
fun SettingsScreen(
    config: AppConfig,
    permissions: PermissionState,
    nextAlarmAt: Long,
    onSaveUploadSettings: (endpoint: String, interval: String, timeout: String, source: String) -> String?,
    onHideRecentsChange: (Boolean) -> Unit,
    onHideLauncherIconChange: (Boolean) -> Unit,
    onRequestLocationPermissions: () -> Unit,
    onRequestPhonePermission: () -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestHealthConnect: () -> Unit,
    onOpenBackgroundLocationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onRequestIgnoreBatteryOptimization: () -> Unit
) {
    val colors = LocalAppColors.current
    var endpoint by remember(config.endpointUrl) { mutableStateOf(config.endpointUrl) }
    var interval by remember(config.intervalMinutes) { mutableStateOf(config.intervalMinutes.toString()) }
    var timeout by remember(config.timeoutSeconds) { mutableStateOf(config.timeoutSeconds.toString()) }
    var source by remember(config.source) { mutableStateOf(config.source) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmHideLauncherIcon by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text("设置", color = colors.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text("上传接口、后台调度与权限管理", color = colors.textSecondary, fontSize = 12.sp)
            }
        }

        item {
            SectionHeader(title = "上传接口与调度")
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                FieldLabel("上传地址")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = endpoint,
                    onValueChange = {
                        endpoint = it
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("https://example.com/api/status_callback", fontSize = 13.sp) },
                    maxLines = 3,
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = colors.textPrimary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors()
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        FieldLabel("间隔（分钟）")
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = interval,
                            onValueChange = {
                                interval = it.filter { ch -> ch.isDigit() }.take(4)
                                error = null
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = colors.textPrimary),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors()
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        FieldLabel("超时（秒）")
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = timeout,
                            onValueChange = {
                                timeout = it.filter { ch -> ch.isDigit() }.take(3)
                                error = null
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = colors.textPrimary),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors()
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 15, 30, 60).forEach { preset ->
                        val active = interval == preset.toString()
                        Text(
                            text = "每 $preset 分钟",
                            color = if (active) colors.accent else colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) colors.accent.copy(alpha = 0.15f) else colors.surface)
                                .border(
                                    1.dp,
                                    if (active) colors.accent.copy(alpha = 0.5f) else colors.border,
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable {
                                    interval = preset.toString()
                                    error = null
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                FieldLabel("来源标识（source）")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = source,
                    onValueChange = {
                        source = it.take(24)
                        error = null
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("phone", fontSize = 13.sp) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = colors.textPrimary),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors()
                )
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error ?: "", color = colors.danger, fontSize = 12.sp)
                }
                Spacer(Modifier.height(14.dp))
                GradientButton(
                    text = "保存上传设置",
                    onClick = {
                        error = onSaveUploadSettings(endpoint, interval, timeout, source)
                    },
                    icon = Icons.Rounded.Save,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            SectionHeader(title = "运行方式")
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(icon = Icons.Rounded.PhoneAndroid, tint = colors.accentSecondary, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("在最近任务中隐藏", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text("开启后不会出现在多任务切换列表", color = colors.textSecondary, fontSize = 12.sp)
                    }
                    AppSwitch(checked = config.hideFromRecents, onCheckedChange = onHideRecentsChange)
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.borderSoft)
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(icon = Icons.Rounded.VisibilityOff, tint = colors.accentTertiary, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("隐藏桌面图标", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "隐藏后可从系统设置 → 应用 → 手机状态探测 → 打开进入",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    AppSwitch(
                        checked = config.hideLauncherIcon,
                        onCheckedChange = { checked ->
                            if (checked) {
                                confirmHideLauncherIcon = true
                            } else {
                                onHideLauncherIconChange(false)
                            }
                        }
                    )
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.borderSoft)
                )
                Spacer(Modifier.height(12.dp))
                KeyValueRow("自动采集", if (config.isRunning) "运行中 · 每 ${config.intervalMinutes} 分钟" else "已暂停")
                KeyValueRow("下次触发", if (nextAlarmAt > 0L) formatTime(nextAlarmAt) else "未调度")
                Text(
                    text = "后台调度使用系统闹钟唤醒。关闭自动采集后仅保留手动上传；部分系统省电策略可能延迟非精确闹钟。",
                    color = colors.textTertiary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }

        item {
            SectionHeader(title = "权限中心", subtitle = "只在使用对应采集项时需要")
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
                PermissionRow(
                    icon = Icons.Rounded.LocationOn,
                    title = "定位权限",
                    detail = "读取最近一次已知位置（精细 / 粗略）",
                    granted = permissions.foregroundLocation,
                    actionLabel = "授权",
                    onAction = onRequestLocationPermissions
                )
                PermissionDivider()
                PermissionRow(
                    icon = Icons.Rounded.MyLocation,
                    title = "后台定位",
                    detail = "后台定时采集位置需设为「始终允许」",
                    granted = permissions.backgroundLocation,
                    actionLabel = "去设置",
                    onAction = onOpenBackgroundLocationSettings
                )
                PermissionDivider()
                PermissionRow(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = "电话状态",
                    detail = "识别 5G / 4G 等移动网络类型与运营商",
                    granted = permissions.phoneState,
                    actionLabel = "授权",
                    onAction = onRequestPhonePermission
                )
                PermissionDivider()
                PermissionRow(
                    icon = Icons.Rounded.Bluetooth,
                    title = "蓝牙连接",
                    detail = "读取已连接耳机的名称与电量",
                    granted = permissions.bluetoothConnect,
                    actionLabel = "授权",
                    onAction = onRequestBluetoothPermission
                )
                PermissionDivider()
                PermissionRow(
                    icon = Icons.Rounded.Notifications,
                    title = "通知使用权",
                    detail = "通过媒体会话读取当前歌曲与播放状态",
                    granted = permissions.mediaAccess,
                    actionLabel = "去开启",
                    onAction = onOpenNotificationAccess
                )
                PermissionDivider()
                PermissionRow(
                    icon = Icons.Rounded.Favorite,
                    title = "Health Connect 心率",
                    detail = if (permissions.healthConnectAvailable) "读取最新心率记录" else "设备未安装或未启用 Health Connect",
                    granted = permissions.healthConnectPermission,
                    actionLabel = if (permissions.healthConnectAvailable) "授权" else "不可用",
                    actionEnabled = permissions.healthConnectAvailable,
                    onAction = onRequestHealthConnect
                )
                PermissionDivider()
                PermissionRow(
                    icon = Icons.Rounded.Alarm,
                    title = "精确闹钟",
                    detail = "保证后台定时任务按设定间隔触发",
                    granted = permissions.exactAlarm,
                    actionLabel = "去开启",
                    onAction = onOpenExactAlarmSettings
                )
                PermissionDivider()
                PermissionRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "忽略电池优化",
                    detail = "降低应用在后台被系统限制的概率",
                    granted = permissions.ignoreBatteryOptimization,
                    actionLabel = "去设置",
                    onAction = onRequestIgnoreBatteryOptimization
                )
            }
        }

        item {
            SectionHeader(title = "关于")
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF122447))
                            .border(1.dp, colors.border, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_launcher_foreground),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(54.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("手机状态探测", color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "版本 ${BuildConfig.VERSION_NAME} · 本地采集与上传",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                KeyValueRow("开源协议", "MITNC-1.0（MIT + NO CLAUDE License）")
                KeyValueRow("数据来源", "手机系统 API、本机小米运动健康 Provider、Health Connect")
                KeyValueRow("界面参考", "Remote Control (Peteroooooooo/remote-control)")
                KeyValueRow("隐私说明", "所有数据仅发送到你自己配置的上传地址；关闭的采集项不采集、不上传")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "本项目为个人自托管数据采集工具，与小米、Redmi 官方无关。",
                    color = colors.textTertiary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }

    if (confirmHideLauncherIcon) {
        AlertDialog(
            onDismissRequest = { confirmHideLauncherIcon = false },
            title = { Text("隐藏桌面图标？") },
            text = {
                Text(
                    "隐藏后桌面启动器中的手机状态探测图标会消失。\n\n" +
                        "之后可以打开：系统设置 → 应用 → 手机状态探测 → 打开。\n" +
                        "若同时开启了“在最近任务中隐藏”，仍然可以通过上述入口进入设置恢复。\n\n" +
                        "也可用 adb 恢复：\nadb shell pm enable top.hugstars.phonestatus/.LauncherAlias"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmHideLauncherIcon = false
                    onHideLauncherIconChange(true)
                }) { Text("隐藏图标") }
            },
            dismissButton = {
                TextButton(onClick = { confirmHideLauncherIcon = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        color = LocalAppColors.current.textSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium
    )
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LocalAppColors.current.accent,
    unfocusedBorderColor = LocalAppColors.current.border,
    focusedContainerColor = LocalAppColors.current.surface,
    unfocusedContainerColor = LocalAppColors.current.surface,
    cursorColor = LocalAppColors.current.accent,
    focusedTextColor = LocalAppColors.current.textPrimary,
    unfocusedTextColor = LocalAppColors.current.textPrimary,
    focusedPlaceholderColor = LocalAppColors.current.textTertiary,
    unfocusedPlaceholderColor = LocalAppColors.current.textTertiary
)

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
    val tint = if (granted) colors.success else colors.warning
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon = icon, tint = tint, size = 38.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(6.dp))
                StatusPill(
                    text = if (granted) "已授权" else "未授权",
                    color = tint,
                    showDot = false
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(detail, color = colors.textSecondary, fontSize = 11.sp, lineHeight = 15.sp)
        }
        if (!granted) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = actionLabel,
                color = if (actionEnabled) colors.accent else colors.textTertiary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (actionEnabled) colors.accent.copy(alpha = 0.12f) else colors.surface)
                    .border(
                        1.dp,
                        if (actionEnabled) colors.accent.copy(alpha = 0.28f) else colors.border,
                        RoundedCornerShape(999.dp)
                    )
                    .clickable(enabled = actionEnabled, onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun PermissionDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(LocalAppColors.current.borderSoft)
    )
}
