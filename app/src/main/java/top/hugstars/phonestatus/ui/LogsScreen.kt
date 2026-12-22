package top.hugstars.phonestatus.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.hugstars.phonestatus.data.HistoryState
import top.hugstars.phonestatus.data.UploadLog
import java.util.Locale

/**
 * 日志页：统计概览与每次上传详情
 */
@Composable
fun LogsScreen(
    history: HistoryState,
    onClearLogs: () -> Unit
) {
    val colors = LocalAppColors.current
    var expandedId by remember { mutableLongStateOf(-1L) }
    var confirmClear by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("上传日志", color = colors.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text("统计上传次数、结果与每次请求详情", color = colors.textSecondary, fontSize = 12.sp)
                }
                if (history.logs.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceStrong)
                            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                            .clickable { confirmClear = true }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.danger, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("清空", color = colors.danger, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                val stats = history.stats
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LogStat("总次数", stats.attempts.toString(), colors.accent, Modifier.weight(1f))
                    LogStat("成功", stats.success.toString(), colors.success, Modifier.weight(1f))
                    LogStat("失败", stats.failure.toString(), colors.danger, Modifier.weight(1f))
                    LogStat(
                        "成功率",
                        String.format(Locale.US, "%.0f%%", stats.successRate * 100),
                        colors.accentTertiary,
                        Modifier.weight(1f)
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
                KeyValueRow("上次尝试", formatTime(stats.lastAttemptAt))
                KeyValueRow("上次成功", formatTime(stats.lastSuccessAt))
                if (stats.lastAttemptAt > 0L) {
                    KeyValueRow("耗时 / 状态", "${stats.lastDurationMs}ms · HTTP ${stats.lastHttpCode ?: "--"}")
                }
                if (stats.lastEndpoint.isNotBlank()) {
                    KeyValueRow("上次地址", stats.lastEndpoint)
                }
                if (stats.lastError.isNotBlank()) {
                    KeyValueRow("上次错误", stats.lastError)
                }
            }
        }

        if (history.logs.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("还没有上传记录", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text("点击首页的「立即上传」或开启自动采集后会出现在这里", color = colors.textSecondary, fontSize = 12.sp)
                    }
                }
            }
        } else {
            item {
                SectionHeader(title = "历史记录", subtitle = "共 ${history.logs.size} 条（最多保留 60 条）")
            }
            items(history.logs, key = { it.id }) { log ->
                LogCard(
                    log = log,
                    expanded = expandedId == log.id,
                    onToggle = { expandedId = if (expandedId == log.id) -1L else log.id }
                )
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("清空上传日志？") },
            text = { Text("日志会被清空，上传统计数据保持不变。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClearLogs()
                }) { Text("清空") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun LogStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(label, color = colors.textSecondary, fontSize = 11.sp)
    }
}

@Composable
private fun LogCard(log: UploadLog, expanded: Boolean, onToggle: () -> Unit) {
    val colors = LocalAppColors.current
    val accent = if (log.success) colors.success else colors.danger
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onToggle,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (log.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (log.trigger == "manual") "手动上传" else "定时采集",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (log.success) "成功" else "失败",
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(formatTime(log.timestamp), color = colors.textSecondary, fontSize = 11.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                val code = log.httpCode?.let { "HTTP $it" } ?: "无响应"
                Text("$code · ${log.durationMs}ms", color = colors.textSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(2.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = log.message,
            color = if (log.success) colors.textSecondary else colors.danger,
            fontSize = 12.sp,
            maxLines = if (expanded) 6 else 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 17.sp
        )
        AnimatedVisibility(visible = expanded) {
            Column(Modifier.padding(top = 10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.borderSoft)
                )
                Spacer(Modifier.height(10.dp))
                KeyValueRow("上传地址", log.endpoint.ifBlank { "--" })
                Spacer(Modifier.height(6.dp))
                LabeledBlock(title = "请求 JSON", text = log.payload.ifBlank { "--" })
                if (log.response.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    LabeledBlock(title = "响应内容", text = log.response)
                }
            }
        }
    }
}

@Composable
private fun LabeledBlock(title: String, text: String) {
    val colors = LocalAppColors.current
    Column {
        Text(title, color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .border(1.dp, colors.borderSoft, RoundedCornerShape(12.dp))
                .padding(10.dp)
        ) {
            MonoText(text = text.take(3000))
        }
    }
}
