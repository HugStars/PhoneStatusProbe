package top.hugstars.phonestatus.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.hugstars.phonestatus.collect.PermissionState
import top.hugstars.phonestatus.config.AppConfig
import top.hugstars.phonestatus.config.CollectItem
import top.hugstars.phonestatus.config.ThemeMode
import top.hugstars.phonestatus.data.HistoryState
import top.hugstars.phonestatus.data.UploadStats
import java.util.Locale

/**
 * 首页：运行状态、采集项开关、快捷上传与最近上传信息
 */
@Composable
fun DashboardScreen(
    config: AppConfig,
    previews: Map<CollectItem, String>,
    previewIssues: List<String>,
    permissions: PermissionState,
    history: HistoryState,
    nextAlarmAt: Long,
    busy: Boolean,
    onAutoToggle: (Boolean) -> Unit,
    onItemToggle: (CollectItem, Boolean) -> Unit,
    onUploadNow: () -> Unit,
    onRefresh: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val missing = missingPermissionHints(config, permissions)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DashboardHeader(
                themeMode = config.themeMode,
                onCycleTheme = onCycleTheme,
                onOpenSettings = onOpenSettings
            )
        }
        item {
            RunControlCard(
                config = config,
                history = history,
                previewIssues = previewIssues,
                nextAlarmAt = nextAlarmAt,
                busy = busy,
                onAutoToggle = onAutoToggle,
                onUploadNow = onUploadNow,
                onRefresh = onRefresh,
                onOpenSettings = onOpenSettings
            )
        }
        if (missing.isNotEmpty()) {
            item {
                MissingPermissionPanel(missing = missing, onClick = onOpenPermissions)
            }
        }
        item {
            SectionHeader(
                title = "采集项",
                subtitle = "关闭后不再采集，也不会出现在上传内容中"
            )
        }
        item {
            CollectItemGrid(config = config, previews = previews, onToggle = onItemToggle)
        }
        item {
            RecentUploadCard(history = history, onClick = onOpenLogs)
        }
    }
}

@Composable
private fun DashboardHeader(
    themeMode: ThemeMode,
    onCycleTheme: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "手机状态探测",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 29.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "本地采集 · 自主上传",
                color = colors.textSecondary,
                fontSize = 12.sp
            )
        }
        WashIconButton(
            icon = themeModeIcon(themeMode),
            contentDescription = "切换主题，当前${themeMode.label}",
            onClick = onCycleTheme
        )
        Spacer(Modifier.width(8.dp))
        WashIconButton(
            icon = Icons.Outlined.Settings,
            contentDescription = "设置",
            onClick = onOpenSettings
        )
    }
}

@Composable
private fun RunControlCard(
    config: AppConfig,
    history: HistoryState,
    previewIssues: List<String>,
    nextAlarmAt: Long,
    busy: Boolean,
    onAutoToggle: (Boolean) -> Unit,
    onUploadNow: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalAppColors.current
    val stats = history.stats
    WashCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "自动采集",
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(8.dp))
                    StatusPill(
                        text = when {
                            busy -> "上传中"
                            config.isRunning -> "运行中"
                            else -> "已暂停"
                        },
                        color = when {
                            busy -> colors.accentText
                            config.isRunning -> colors.successText
                            else -> colors.textSecondary
                        }
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = runSubtitle(config, nextAlarmAt),
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            WashSwitch(checked = config.autoCollectEnabled, onCheckedChange = onAutoToggle)
        }
        Spacer(Modifier.height(14.dp))
        EndpointRow(endpoint = config.endpointUrl, onClick = onOpenSettings)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WashButton(
                text = "立即上传",
                onClick = onUploadNow,
                modifier = Modifier.weight(1f),
                variant = WashButtonVariant.PRIMARY,
                icon = Icons.Outlined.CloudUpload,
                loading = busy
            )
            WashButton(
                text = "刷新",
                onClick = onRefresh,
                modifier = Modifier.weight(1f),
                variant = WashButtonVariant.SOFT,
                icon = Icons.Outlined.Refresh
            )
        }
        if (stats.lastAttemptAt > 0L) {
            Spacer(Modifier.height(10.dp))
            LastUploadLine(stats)
        }
        if (previewIssues.isNotEmpty() && config.anyItemEnabled) {
            Spacer(Modifier.height(8.dp))
            val extra = if (previewIssues.size > 2) " 等 ${previewIssues.size} 项" else ""
            Text(
                text = "采集提示：${previewIssues.take(2).joinToString("；")}$extra",
                color = colors.warningText,
                fontSize = 11.sp,
                lineHeight = 17.sp
            )
        }
        Spacer(Modifier.height(14.dp))
        WashDivider()
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WashStat(
                label = "成功",
                value = stats.success.toString(),
                color = colors.successText,
                modifier = Modifier.weight(1f)
            )
            WashStat(
                label = "失败",
                value = stats.failure.toString(),
                color = colors.dangerText,
                modifier = Modifier.weight(1f)
            )
            WashStat(
                label = "成功率",
                value = String.format(Locale.US, "%.0f%%", stats.successRate * 100),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun EndpointRow(endpoint: String, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.soft)
            .border(1.dp, colors.line, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Link,
            contentDescription = null,
            tint = colors.textFaint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = endpoint.ifBlank { "尚未配置上传地址" },
            color = if (endpoint.isBlank()) colors.warningText else colors.textSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (endpoint.isBlank()) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = "去配置",
                color = colors.accentText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun LastUploadLine(stats: UploadStats) {
    val colors = LocalAppColors.current
    val ok = stats.lastError.isBlank()
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = if (ok) colors.successText else colors.dangerText,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(15.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (ok) {
                "上次上传 ${formatTime(stats.lastSuccessAt)}" +
                    (stats.lastHttpCode?.let { " · HTTP $it" } ?: "")
            } else {
                "上次失败 ${formatTime(stats.lastAttemptAt)} · ${stats.lastError}"
            },
            color = if (ok) colors.textSecondary else colors.dangerText,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MissingPermissionPanel(missing: List<String>, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    WashPanel(
        tone = colors.warning,
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Icon(
            imageVector = Icons.Outlined.WarningAmber,
            contentDescription = null,
            tint = colors.warningText,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "有权限尚未开启",
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = missing.joinToString("、"),
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "去授权",
            color = colors.accentText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun CollectItemGrid(
    config: AppConfig,
    previews: Map<CollectItem, String>,
    onToggle: (CollectItem, Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CollectItem.values().toList().chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { item ->
                    CollectItemCard(
                        item = item,
                        enabled = item in config.enabledItems,
                        preview = previews[item],
                        modifier = Modifier.weight(1f),
                        onToggle = { enabled -> onToggle(item, enabled) }
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CollectItemCard(
    item: CollectItem,
    enabled: Boolean,
    preview: String?,
    modifier: Modifier = Modifier,
    onToggle: (Boolean) -> Unit
) {
    val colors = LocalAppColors.current
    val tint = if (enabled) itemTint(item) else colors.textFaint
    WashCard(
        modifier = modifier,
        onClick = { onToggle(!enabled) },
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon = itemIcon(item), tint = tint, size = 36.dp)
            Spacer(Modifier.weight(1f))
            WashSwitch(checked = enabled, onCheckedChange = onToggle)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.title,
            color = if (enabled) colors.textPrimary else colors.textSecondary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = if (enabled) preview ?: "等待采集" else "已关闭",
            color = if (enabled) colors.textTertiary else colors.textFaint,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.heightIn(min = 32.dp)
        )
    }
}

@Composable
private fun RecentUploadCard(history: HistoryState, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    val last = history.logs.firstOrNull()
    WashCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "最近上传",
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = when {
                        last == null -> "还没有上传记录"
                        last.success -> "${formatTime(last.timestamp)} · 成功 · ${last.durationMs}ms"
                        else -> "${formatTime(last.timestamp)} · 失败 · ${last.message}"
                    },
                    color = if (last?.success == false) colors.dangerText else colors.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "全部日志",
                color = colors.accentText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = colors.textFaint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * 运行状态副标题
 * @param config 当前配置
 * @param nextAlarmAt 下次触发时间
 * @returns 状态说明文本
 */
private fun runSubtitle(config: AppConfig, nextAlarmAt: Long): String = when {
    config.isRunning && nextAlarmAt > 0L ->
        "每 ${config.intervalMinutes} 分钟 · 下次约 ${formatTime(nextAlarmAt, withDate = false)}"
    config.isRunning -> "每 ${config.intervalMinutes} 分钟"
    else -> "已暂停，可手动上传"
}

/**
 * 根据采集项选择图标
 * @param item 采集项
 * @returns 图标
 */
fun itemIcon(item: CollectItem): ImageVector = when (item) {
    CollectItem.PHONE_BATTERY -> Icons.Outlined.BatteryChargingFull
    CollectItem.NETWORK -> Icons.Outlined.Wifi
    CollectItem.LOCATION -> Icons.Outlined.LocationOn
    CollectItem.AUDIO -> Icons.AutoMirrored.Outlined.VolumeUp
    CollectItem.EARPHONE -> Icons.Outlined.Headphones
    CollectItem.MEDIA -> Icons.Outlined.MusicNote
    CollectItem.WATCH -> Icons.Outlined.Watch
    CollectItem.HEART_RATE -> Icons.Outlined.Favorite
}

/**
 * 根据采集项选择 WashUI 语义色
 * @param item 采集项
 * @returns 语义色
 */
@Composable
fun itemTint(item: CollectItem): Color {
    val colors = LocalAppColors.current
    return when (item) {
        CollectItem.PHONE_BATTERY -> colors.successText
        CollectItem.NETWORK -> colors.accentText
        CollectItem.LOCATION -> colors.warningText
        CollectItem.AUDIO -> colors.helpText
        CollectItem.EARPHONE -> colors.accentText
        CollectItem.MEDIA -> colors.helpText
        CollectItem.WATCH -> colors.warningText
        CollectItem.HEART_RATE -> colors.dangerText
    }
}

/**
 * 计算当前启用项缺失的关键权限提示
 * @param config 当前配置
 * @param permissions 权限快照
 * @returns 缺失权限名称列表
 */
fun missingPermissionHints(config: AppConfig, permissions: PermissionState): List<String> {
    val items = config.enabledItems
    val result = mutableListOf<String>()
    if (CollectItem.NETWORK in items && !permissions.phoneState) result += "电话状态"
    if (CollectItem.LOCATION in items && !permissions.foregroundLocation) result += "定位"
    if (CollectItem.LOCATION in items && permissions.foregroundLocation && !permissions.backgroundLocation) {
        result += "后台定位"
    }
    if (CollectItem.EARPHONE in items && !permissions.bluetoothConnect) result += "蓝牙连接"
    if (CollectItem.MEDIA in items && !permissions.mediaAccess) result += "通知使用权"
    if (CollectItem.HEART_RATE in items && !permissions.healthConnectPermission) {
        result += "Health Connect 心率"
    }
    if (config.autoCollectEnabled && !permissions.exactAlarm) result += "精确闹钟"
    return result
}
