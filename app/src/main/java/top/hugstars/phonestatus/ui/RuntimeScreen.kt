package top.hugstars.phonestatus.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import top.hugstars.phonestatus.data.RuntimeSnapshot
import top.hugstars.phonestatus.data.WakeupRecord
import top.hugstars.phonestatus.data.WakeupState
import top.hugstars.phonestatus.data.WakeupType
import top.hugstars.phonestatus.data.formatByteCount
import top.hugstars.phonestatus.data.formatProcessUptime

/**
 * 运行信息页：内存 / 存储资源占用与后台唤醒记录
 * @param runtimeFlow 运行时资源快照流（仅资源卡片订阅，避免轮询触发整页重组）
 * @param wakeup 唤醒统计与记录
 * @param nextAlarmAt 下次定时唤醒时间
 * @param onRefresh 刷新运行信息（进入页面后每秒自动刷新，也可手动刷新）
 * @param onReleaseMemory 触发内存回收
 */
@Composable
fun RuntimeScreen(
    runtimeFlow: StateFlow<RuntimeSnapshot>,
    wakeup: WakeupState,
    nextAlarmAt: Long,
    onRefresh: () -> Unit,
    onReleaseMemory: () -> Unit
) {
    LaunchedEffect(Unit) {
        while (true) {
            onRefresh()
            delay(1000L)
        }
    }
    WashPageScaffold(
        title = "运行信息",
        actions = {
            WashIconButton(
                icon = Icons.Outlined.Refresh,
                contentDescription = "刷新运行信息",
                onClick = onRefresh
            )
        }
    ) { topPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = topPadding,
                bottom = 132.dp
            )
        ) {
            item {
                val runtime by runtimeFlow.collectAsStateWithLifecycle()
                ResourceCard(runtime, onReleaseMemory)
            }
            item { Spacer(Modifier.height(14.dp)) }
            item { WakeupSummaryCard(wakeup = wakeup, nextAlarmAt = nextAlarmAt) }
            item { Spacer(Modifier.height(14.dp)) }
            item { WakeupRecordsHeader() }
            val sortedRecords = wakeup.records.sortedByDescending { it.timestamp }
            if (sortedRecords.isEmpty()) {
                item { WakeupRecordsEmpty() }
            } else {
                itemsIndexed(sortedRecords, key = { _, record -> record.id }) { index, record ->
                    WakeupRecordRow(
                        record = record,
                        isFirst = index == 0,
                        isLast = index == sortedRecords.lastIndex
                    )
                }
            }
        }
    }
}

@Composable
private fun ResourceCard(runtime: RuntimeSnapshot, onReleaseMemory: () -> Unit) {
    val colors = LocalAppColors.current
    WashCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        WashCardHeader(
            title = "内存与存储",
            trailing = {
                WashButton(
                    text = "释放",
                    onClick = onReleaseMemory,
                    variant = WashButtonVariant.LINE,
                    size = WashButtonSize.SM
                )
            }
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WashStat(
                label = "进程 PSS",
                value = formatByteCount(runtime.totalPssKb * 1024L),
                color = colors.accentText,
                modifier = Modifier.weight(1f)
            )
            WashStat(
                label = "Java 堆 PSS",
                value = formatByteCount(runtime.javaHeapKb * 1024L),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WashStat(
                label = "Native 堆",
                value = formatByteCount(runtime.nativeHeapKb * 1024L),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            WashStat(
                label = "数据占用",
                value = formatByteCount(runtime.dataBytes),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        WashDivider()
        Spacer(Modifier.height(10.dp))
        KeyValueRow(
            "进程运行",
            if (runtime.processUptimeMs > 0L) {
                formatProcessUptime(runtime.processUptimeMs)
            } else {
                "--"
            }
        )
        if (runtime.javaHeapMaxBytes > 0L) {
            KeyValueRow(
                "Java 堆已用",
                "${formatByteCount(runtime.javaHeapUsedBytes)} / ${formatByteCount(runtime.javaHeapMaxBytes)}"
            )
        }
        KeyValueRow("采样时间", formatTime(runtime.sampledAt))
    }
}

@Composable
private fun WakeupSummaryCard(wakeup: WakeupState, nextAlarmAt: Long) {
    val colors = LocalAppColors.current
    val stats = wakeup.stats
    WashCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        WashCardHeader(title = "唤醒概览")
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WashStat(
                label = "累计唤醒",
                value = stats.totalCount.toString(),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            WashStat(
                label = "今日唤醒",
                value = stats.todayCount.toString(),
                color = colors.accentText,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        WashDivider()
        Spacer(Modifier.height(10.dp))
        KeyValueRow(
            "下次定时唤醒",
            if (nextAlarmAt > 0L) formatTime(nextAlarmAt) else "未调度"
        )
        KeyValueRow(
            "上次唤醒",
            if (stats.lastWakeAt > 0L) {
                "${formatTime(stats.lastWakeAt)} · ${wakeupTypeLabel(stats.lastType)}"
            } else {
                "暂无"
            }
        )
        if (stats.lastWakeAt > 0L) {
            val resultColor = when (stats.lastSuccess) {
                true -> colors.successText
                false -> colors.dangerText
                null -> colors.accentText
            }
            KeyValueRow(
                label = "上次结果",
                value = stats.lastMessage.ifBlank { "--" },
                valueColor = resultColor
            )
        }
    }
}

@Composable
private fun WakeupRecordsHeader() {
    val colors = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .timelineCardSegment(isFirst = true, isLast = false, colors = colors)
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
    ) {
        WashCardHeader(title = "唤醒记录")
    }
}

@Composable
private fun WakeupRecordsEmpty() {
    val colors = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .timelineCardSegment(isFirst = false, isLast = true, colors = colors)
            .padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "暂无后台唤醒记录",
            color = colors.textSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "开启自动采集后记录在这里",
            color = colors.textTertiary,
            fontSize = 11.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * 按时间线排布的唤醒记录行
 * @param record 唤醒记录
 * @param isFirst 是否首条记录
 * @param isLast 是否末条记录
 */
@Composable
private fun WakeupRecordRow(record: WakeupRecord, isFirst: Boolean, isLast: Boolean) {
    val colors = LocalAppColors.current
    val tone = when (record.success) {
        true -> colors.successText
        false -> colors.dangerText
        null -> colors.accentText
    }
    val icon = when {
        record.success == false -> Icons.Outlined.ErrorOutline
        record.type == WakeupType.LOCK_SKIP -> Icons.Outlined.Bedtime
        else -> Icons.Outlined.CheckCircle
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .timelineCardSegment(isFirst = false, isLast = isLast, colors = colors)
            .height(IntrinsicSize.Min)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        TimelineTime(
            timestamp = record.timestamp,
            modifier = Modifier.padding(top = 9.dp, bottom = 12.dp)
        )
        Spacer(Modifier.width(8.dp))
        TimelineAxis(
            isFirst = isFirst,
            isLast = isLast,
            icon = icon,
            tint = tone
        )
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 11.dp, bottom = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = wakeupTypeLabel(record.type),
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Spacer(Modifier.width(6.dp))
                StatusPill(
                    text = wakeupStatusLabel(record),
                    color = tone,
                    showDot = false
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = record.message.ifBlank { "--" },
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 将唤醒事件类型转换为显示文案
 * @param type 事件类型
 * @returns 中文文案
 */
private fun wakeupTypeLabel(type: String): String = when (type) {
    WakeupType.ALARM -> "定时唤醒"
    WakeupType.BOOT -> "开机恢复"
    WakeupType.UPDATE -> "更新恢复"
    WakeupType.UNLOCK -> "解锁恢复"
    WakeupType.LOCK_SKIP -> "锁屏暂停"
    else -> "后台事件"
}

/**
 * 将唤醒记录结果转换为显示文案
 * @param record 唤醒记录
 * @returns 中文文案
 */
private fun wakeupStatusLabel(record: WakeupRecord): String = when {
    record.type == WakeupType.LOCK_SKIP -> "已暂停"
    record.success == true -> "成功"
    record.success == false -> "失败"
    else -> "已恢复"
}
