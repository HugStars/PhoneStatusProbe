package top.hugstars.phonestatus.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.hugstars.phonestatus.R
import top.hugstars.phonestatus.config.CollectItem
import top.hugstars.phonestatus.collect.PermissionState
import top.hugstars.phonestatus.config.AppConfig
import top.hugstars.phonestatus.data.HistoryState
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
    onOpenPermissions: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalAppColors.current
    val missing = missingPermissionHints(config, permissions)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppMark()
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("手机状态探测", color = colors.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "本地采集 · 自主上传",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }
                StatusPill(
                    text = when {
                        busy -> "上传中"
                        config.isRunning -> "运行中"
                        else -> "已暂停"
                    },
                    color = when {
                        busy -> colors.accent
                        config.isRunning -> colors.success
                        else -> colors.textSecondary
                    }
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceStrong)
                        .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "设置", tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("自动采集", color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = when {
                                config.isRunning && nextAlarmAt > 0L ->
                                    "每 ${config.intervalMinutes} 分钟 · 下次约 ${formatTime(nextAlarmAt, withDate = false)}"
                                config.isRunning -> "每 ${config.intervalMinutes} 分钟"
                                else -> "已暂停，可手动上传"
                            },
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    AppSwitch(checked = config.autoCollectEnabled, onCheckedChange = onAutoToggle)
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = config.endpointUrl.ifBlank { "尚未配置上传地址" },
                        color = if (config.endpointUrl.isBlank()) colors.warning else colors.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradientButton(
                        text = "立即上传",
                        onClick = onUploadNow,
                        loading = busy,
                        icon = Icons.Rounded.CloudUpload,
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryButton(
                        text = "刷新",
                        onClick = onRefresh,
                        icon = Icons.Rounded.Refresh,
                        modifier = Modifier.weight(1f)
                    )
                }
                val stats = history.stats
                if (stats.lastAttemptAt > 0L) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (stats.lastError.isBlank()) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (stats.lastError.isBlank()) colors.success else colors.danger,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (stats.lastError.isBlank()) {
                                "上次上传 ${formatTime(stats.lastSuccessAt)}" +
                                    (stats.lastHttpCode?.let { " · HTTP $it" } ?: "")
                            } else {
                                "上次失败 ${formatTime(stats.lastAttemptAt)} · ${stats.lastError}"
                            },
                            color = if (stats.lastError.isBlank()) colors.textSecondary else colors.danger,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (previewIssues.isNotEmpty() && config.anyItemEnabled) {
                    Spacer(Modifier.height(8.dp))
                    val extra = if (previewIssues.size > 2) " 等 ${previewIssues.size} 项" else ""
                    Text(
                        text = "采集提示：${previewIssues.take(2).joinToString("；")}$extra",
                        color = colors.warning,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        if (missing.isNotEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenPermissions,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = colors.warning, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("有权限尚未开启", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = missing.joinToString("、"),
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text("去授权", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    modifier = Modifier.weight(1f),
                    label = "成功",
                    value = history.stats.success.toString(),
                    color = colors.success
                )
                StatTile(
                    modifier = Modifier.weight(1f),
                    label = "失败",
                    value = history.stats.failure.toString(),
                    color = colors.danger
                )
                StatTile(
                    modifier = Modifier.weight(1f),
                    label = "成功率",
                    value = String.format(Locale.US, "%.0f%%", history.stats.successRate * 100),
                    color = colors.accent
                )
            }
        }

        item {
            SectionHeader(
                title = "采集项",
                subtitle = "关闭后不再采集，也不会出现在上传内容中"
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CollectItem.values().toList().chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { item ->
                            CollectItemCard(
                                item = item,
                                enabled = item in config.enabledItems,
                                preview = previews[item],
                                modifier = Modifier.weight(1f),
                                onToggle = { onItemToggle(item, it) }
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenLogs,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("最近上传", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(3.dp))
                        val last = history.logs.firstOrNull()
                        Text(
                            text = when {
                                last == null -> "还没有上传记录"
                                last.success -> "${formatTime(last.timestamp)} · 成功 · ${last.durationMs}ms"
                                else -> "${formatTime(last.timestamp)} · 失败 · ${last.message}"
                            },
                            color = if (last?.success == false) colors.danger else colors.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text("全部日志", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun AppMark() {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF162A55), Color(0xFF08152C))))
            .border(1.dp, Color(0x33FFFFFF), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(50.dp)
        )
    }
}

@Composable
private fun StatTile(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: Color
) {
    val colors = LocalAppColors.current
    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Text(value, color = color, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(label, color = colors.textSecondary, fontSize = 12.sp)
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
    val tint = itemTint(item)
    val alpha = if (enabled) 1f else 0.55f
    GlassCard(
        modifier = modifier,
        onClick = { onToggle(!enabled) },
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon = itemIcon(item), tint = tint.copy(alpha = alpha), size = 40.dp)
            Spacer(Modifier.weight(1f))
            AppSwitch(checked = enabled, onCheckedChange = onToggle)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = item.title,
            color = colors.textPrimary.copy(alpha = alpha),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (enabled) (preview ?: "等待采集") else "已关闭",
            color = if (enabled) colors.textSecondary else colors.textTertiary,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * 根据采集项选择图标
 */
fun itemIcon(item: CollectItem): ImageVector = when (item) {
    CollectItem.PHONE_BATTERY -> Icons.Rounded.BatteryChargingFull
    CollectItem.NETWORK -> Icons.Rounded.Wifi
    CollectItem.LOCATION -> Icons.Rounded.LocationOn
    CollectItem.AUDIO -> Icons.Rounded.VolumeUp
    CollectItem.EARPHONE -> Icons.Rounded.Headphones
    CollectItem.MEDIA -> Icons.Rounded.MusicNote
    CollectItem.WATCH -> Icons.Rounded.Watch
    CollectItem.HEART_RATE -> Icons.Rounded.Favorite
}

/**
 * 根据采集项选择主题色
 */
@Composable
fun itemTint(item: CollectItem): Color {
    val colors = LocalAppColors.current
    return when (item) {
        CollectItem.PHONE_BATTERY -> colors.success
        CollectItem.NETWORK -> colors.accent
        CollectItem.LOCATION -> Color(0xFFFF8A65)
        CollectItem.AUDIO -> colors.accentSecondary
        CollectItem.EARPHONE -> Color(0xFF2DD4BF)
        CollectItem.MEDIA -> colors.accentTertiary
        CollectItem.WATCH -> Color(0xFFFFB74D)
        CollectItem.HEART_RATE -> colors.danger
    }
}

/**
 * 计算当前启用项缺失的关键权限提示
 */
fun missingPermissionHints(config: AppConfig, permissions: PermissionState): List<String> {
    val items = config.enabledItems
    val result = mutableListOf<String>()
    if (CollectItem.NETWORK in items && !permissions.phoneState) result += "电话状态"
    if (CollectItem.LOCATION in items && !permissions.foregroundLocation) result += "定位"
    if (CollectItem.LOCATION in items && permissions.foregroundLocation && !permissions.backgroundLocation) result += "后台定位"
    if (CollectItem.EARPHONE in items && !permissions.bluetoothConnect) result += "蓝牙连接"
    if (CollectItem.MEDIA in items && !permissions.mediaAccess) result += "通知使用权"
    if (CollectItem.HEART_RATE in items && !permissions.healthConnectPermission) result += "Health Connect 心率"
    if (config.autoCollectEnabled && !permissions.exactAlarm) result += "精确闹钟"
    return result
}
