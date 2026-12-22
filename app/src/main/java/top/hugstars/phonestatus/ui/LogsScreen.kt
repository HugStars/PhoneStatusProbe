package top.hugstars.phonestatus.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    var expandedId by remember { mutableLongStateOf(-1L) }
    var confirmClear by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LogsHeader(
                hasLogs = history.logs.isNotEmpty(),
                onClearClick = { confirmClear = true }
            )
        }
        item { StatsCard(history = history) }
        if (history.logs.isEmpty()) {
            item { LogsEmptyCard() }
        } else {
            item {
                SectionHeader(
                    title = "历史记录",
                    subtitle = "共 ${history.logs.size} 条 · 最多保留 60 条"
                )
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
        WashDialog(
            title = "清空上传日志？",
            message = "日志会被清空，上传统计数据保持不变。",
            confirmLabel = "清空",
            confirmVariant = WashButtonVariant.DANGER,
            onConfirm = {
                confirmClear = false
                onClearLogs()
            },
            onDismiss = { confirmClear = false }
        )
    }
}

@Composable
private fun LogsHeader(hasLogs: Boolean, onClearClick: () -> Unit) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "上传日志",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 29.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "统计上传次数、结果与每次请求详情",
                color = colors.textSecondary,
                fontSize = 12.sp
            )
        }
        if (hasLogs) {
            Spacer(Modifier.width(8.dp))
            WashButton(
                text = "清空",
                onClick = onClearClick,
                variant = WashButtonVariant.DANGER,
                size = WashButtonSize.SM,
                icon = Icons.Outlined.DeleteOutline
            )
        }
    }
}

@Composable
private fun StatsCard(history: HistoryState) {
    val colors = LocalAppColors.current
    val stats = history.stats
    WashCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        WashCardHeader(title = "上传统计")
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WashStat(
                label = "总次数",
                value = stats.attempts.toString(),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
                compact = true
            )
            WashStat(
                label = "成功",
                value = stats.success.toString(),
                color = colors.successText,
                modifier = Modifier.weight(1f),
                compact = true
            )
            WashStat(
                label = "失败",
                value = stats.failure.toString(),
                color = colors.dangerText,
                modifier = Modifier.weight(1f),
                compact = true
            )
            WashStat(
                label = "成功率",
                value = String.format(Locale.US, "%.0f%%", stats.successRate * 100),
                color = colors.accentText,
                modifier = Modifier.weight(1f),
                compact = true
            )
        }
        Spacer(Modifier.height(12.dp))
        WashDivider()
        Spacer(Modifier.height(10.dp))
        KeyValueRow("上次尝试", formatTime(stats.lastAttemptAt))
        KeyValueRow("上次成功", formatTime(stats.lastSuccessAt))
        if (stats.lastAttemptAt > 0L) {
            KeyValueRow(
                "耗时 / 状态",
                "${stats.lastDurationMs}ms · HTTP ${stats.lastHttpCode ?: "--"}"
            )
        }
        if (stats.lastEndpoint.isNotBlank()) {
            KeyValueRow("上次地址", stats.lastEndpoint)
        }
        if (stats.lastError.isNotBlank()) {
            KeyValueRow("上次错误", stats.lastError)
        }
    }
}

@Composable
private fun LogsEmptyCard() {
    val colors = LocalAppColors.current
    WashCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(colors.soft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(25.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "还没有上传记录",
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "点击首页的「立即上传」或开启自动采集后，记录会显示在这里",
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun LogCard(log: UploadLog, expanded: Boolean, onToggle: () -> Unit) {
    val colors = LocalAppColors.current
    val accent = if (log.success) colors.successText else colors.dangerText
    WashCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onToggle,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (log.success) {
                        Icons.Outlined.CheckCircle
                    } else {
                        Icons.Outlined.ErrorOutline
                    },
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(17.dp)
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
                    Spacer(Modifier.width(6.dp))
                    StatusPill(
                        text = if (log.success) "成功" else "失败",
                        color = accent,
                        showDot = false
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = formatTime(log.timestamp),
                    color = colors.textTertiary,
                    fontSize = 11.sp
                )
            }
            Spacer(Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.End) {
                val code = log.httpCode?.let { "HTTP $it" } ?: "无响应"
                Text(
                    text = "$code · ${log.durationMs}ms",
                    color = colors.textTertiary,
                    fontSize = 11.sp,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "收起详情" else "展开详情",
                    tint = colors.textFaint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = log.message,
            color = if (log.success) colors.textSecondary else colors.dangerText,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            maxLines = if (expanded) 6 else 2,
            overflow = TextOverflow.Ellipsis
        )
        AnimatedVisibility(visible = expanded) {
            Column(Modifier.padding(top = 12.dp)) {
                WashDivider()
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
    val shape = RoundedCornerShape(8.dp)
    Column {
        Text(
            text = title,
            color = colors.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.codeBg)
                .border(1.dp, colors.line, shape)
                .padding(10.dp)
        ) {
            MonoText(text = text.take(3000))
        }
    }
}
