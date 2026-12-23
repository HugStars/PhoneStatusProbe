package top.hugstars.phonestatus.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import top.hugstars.phonestatus.data.HistoryState
import top.hugstars.phonestatus.data.UploadLog
import java.util.Locale

/** 日志列表筛选条件 */
private enum class LogFilter(val label: String) {
    ALL("全部"),
    SUCCESS("成功"),
    FAILURE("失败")
}

/**
 * 将日志触发类型转换为显示文案
 * @param trigger 触发方式
 * @returns 中文文案
 */
private fun logTriggerLabel(trigger: String): String = when (trigger) {
    "manual" -> "手动上传"
    "schedule_bg" -> "后台采集"
    "schedule_lock" -> "锁屏采集"
    "schedule" -> "定时采集"
    else -> trigger.ifBlank { "上传记录" }
}

/** 日志详情遮罩颜色，与 Material 底部弹框默认遮罩一致 */
private val SHEET_SCRIM_COLOR = Color.Black.copy(alpha = 0.32f)

/**
 * 日志页：统计概览与每次上传详情
 */
@Composable
fun LogsScreen(
    history: HistoryState,
    selectedLog: UploadLog?,
    onSelectLog: (UploadLog) -> Unit,
    onClearLogs: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(LogFilter.ALL) }
    val filteredLogs = when (filter) {
        LogFilter.ALL -> history.logs
        LogFilter.SUCCESS -> history.logs.filter { it.success }
        LogFilter.FAILURE -> history.logs.filter { !it.success }
    }.sortedByDescending { it.timestamp }
    WashPageScaffold(
        title = "上传日志",
        actions = {
            if (history.logs.isNotEmpty()) {
                WashButton(
                    text = "清空",
                    onClick = { confirmClear = true },
                    variant = WashButtonVariant.DANGER,
                    size = WashButtonSize.SM,
                    icon = Icons.Outlined.DeleteOutline
                )
            }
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
                StatsCard(
                    history = history,
                    filter = filter,
                    onFilterChange = { filter = it }
                )
            }
            item { Spacer(Modifier.height(14.dp)) }
            if (history.logs.isEmpty()) {
                item { LogsEmptyCard() }
            } else {
                val filterSubtitle = if (filter == LogFilter.ALL) {
                    null
                } else {
                    "已筛选：${filter.label} · ${filteredLogs.size} 条"
                }
                item { TimelineHistoryHeader(subtitle = filterSubtitle) }
                if (filteredLogs.isEmpty()) {
                    item { LogsFilterEmptyCard(filter.label) }
                } else {
                    itemsIndexed(filteredLogs, key = { _, log -> log.id }) { index, log ->
                        TimelineLogRow(
                            log = log,
                            isFirst = index == 0,
                            isLast = index == filteredLogs.lastIndex,
                            onClick = { onSelectLog(log) }
                        )
                    }
                }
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
                filter = LogFilter.ALL
                onClearLogs()
            },
            onDismiss = { confirmClear = false }
        )
    }
}

/**
 * 历史记录卡片头部，置于时间线卡片内部
 * @param subtitle 筛选提示，未筛选时为 null
 */
@Composable
private fun TimelineHistoryHeader(subtitle: String?) {
    val colors = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .timelineCardSegment(isFirst = true, isLast = false, colors = colors)
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
    ) {
        WashCardHeader(title = "历史记录")
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun StatsCard(
    history: HistoryState,
    filter: LogFilter,
    onFilterChange: (LogFilter) -> Unit
) {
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
                compact = true,
                selected = filter == LogFilter.ALL,
                onClick = { onFilterChange(LogFilter.ALL) }
            )
            WashStat(
                label = "成功",
                value = stats.success.toString(),
                color = colors.successText,
                modifier = Modifier.weight(1f),
                compact = true,
                selected = filter == LogFilter.SUCCESS,
                onClick = { onFilterChange(LogFilter.SUCCESS) }
            )
            WashStat(
                label = "失败",
                value = stats.failure.toString(),
                color = colors.dangerText,
                modifier = Modifier.weight(1f),
                compact = true,
                selected = filter == LogFilter.FAILURE,
                onClick = { onFilterChange(LogFilter.FAILURE) }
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
            KeyValueRow("上次地址", stats.lastEndpoint, breakAll = true)
        }
        if (stats.lastError.isNotBlank()) {
            KeyValueRow("上次错误", stats.lastError)
        }
    }
}

@Composable
private fun LogsEmptyCard() {
    val colors = LocalAppColors.current
    WashCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        WashCardHeader(title = "历史记录")
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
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
                text = "手动上传或开启自动采集后，记录会显示在这里",
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun LogsFilterEmptyCard(filterLabel: String) {
    val colors = LocalAppColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .timelineCardSegment(isFirst = false, isLast = true, colors = colors)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "没有${filterLabel}记录",
            color = colors.textSecondary,
            fontSize = 13.sp
        )
    }
}

/**
 * 按时间线排布的日志条目，单条独立懒加载；相邻条目拼接成一张卡片
 * @param log 上传日志
 * @param isFirst 是否首条记录
 * @param isLast 是否末条记录
 * @param onClick 点击查看详情
 */
@Composable
private fun TimelineLogRow(
    log: UploadLog,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalAppColors.current
    val accent = if (log.success) colors.successText else colors.dangerText
    val icon = if (log.success) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .timelineCardSegment(isFirst = false, isLast = isLast, colors = colors)
            .height(IntrinsicSize.Min)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.Top
    ) {
        TimelineTime(
            timestamp = log.timestamp,
            modifier = Modifier.padding(start = 16.dp, top = 9.dp, bottom = 12.dp)
        )
        Spacer(Modifier.width(8.dp))
        TimelineAxis(
            isFirst = isFirst,
            isLast = isLast,
            icon = icon,
            tint = accent
        )
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 11.dp, end = 16.dp, bottom = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = logTriggerLabel(log.trigger),
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(6.dp))
                StatusPill(
                    text = if (log.success) "成功" else "失败",
                    color = accent,
                    showDot = false
                )
            }
            Spacer(Modifier.height(3.dp))
            val code = log.httpCode?.let { "HTTP $it" } ?: "无响应"
            Text(
                text = "$code · ${log.durationMs}ms",
                color = colors.textTertiary,
                fontSize = 11.sp,
                maxLines = 1
            )
            if (!log.success && log.message.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    text = log.message,
                    color = colors.dangerText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(lineBreak = LineBreak.Simple)
                )
            }
        }
    }
}

/**
 * 上传详情底部弹框：在当前页面内绘制，遮罩覆盖状态栏与底部导航
 * @param log 上传日志
 * @param onDismiss 关闭动画结束回调
 */
@Composable
fun LogDetailOverlay(log: UploadLog, onDismiss: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    val requestDismiss: () -> Unit = {
        if (!closing) {
            closing = true
            visible = false
        }
    }
    LaunchedEffect(Unit) { visible = true }
    LaunchedEffect(visible) {
        if (!visible && closing) {
            delay(240L)
            onDismiss()
        }
    }
    BackHandler(onBack = requestDismiss)
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SHEET_SCRIM_COLOR)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = requestDismiss
                    )
            )
        }
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(tween(260)) { it },
            exit = slideOutVertically(tween(220)) { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            LogDetailPanel(log = log, onDismissRequest = requestDismiss)
        }
    }
}

/**
 * 底部详情面板：固定标题、可滚动正文、禁用过度滚动回弹
 * @param log 上传日志
 * @param onDismissRequest 请求关闭回调
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LogDetailPanel(log: UploadLog, onDismissRequest: () -> Unit) {
    val colors = LocalAppColors.current
    val sheetHeight = (LocalConfiguration.current.screenHeightDp.dp * 0.6f)
        .coerceAtMost(720.dp)
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var panelHeightPx by remember { mutableIntStateOf(0) }
    val scrollState = rememberScrollState()
    val dragAtTop = remember { mutableStateOf(false) }
    val dragDismissed = remember { mutableStateOf(false) }
    val accent = if (log.success) colors.successText else colors.dangerText
    val currentDismiss by rememberUpdatedState(onDismissRequest)
    val dismissThreshold = { panelHeightPx * 0.18f }
    val settlePanel: () -> Unit = {
        if (dragOffset > dismissThreshold()) {
            if (!dragDismissed.value) {
                dragDismissed.value = true
                currentDismiss()
            }
        } else if (dragOffset > 0f) {
            dragOffset = 0f
        }
    }
    val panelScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                // 只有本次手势开始时内容已在顶部，才允许继续下拉拖动弹框
                if (available.y <= 0f || !dragAtTop.value) return Offset.Zero
                dragOffset = (dragOffset + available.y).coerceAtLeast(0f)
                if (dragOffset > dismissThreshold() && !dragDismissed.value) {
                    dragDismissed.value = true
                    currentDismiss()
                }
                return Offset(0f, available.y)
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity
            ): Velocity {
                if (!dragDismissed.value && dragOffset > 0f) dragOffset = 0f
                return Velocity.Zero
            }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(sheetHeight)
            .graphicsLayer { translationY = dragOffset }
            .onSizeChanged { panelHeightPx = it.height }
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(colors.dialog)
            .nestedScroll(panelScrollConnection)
    ) {
        DetailHandle(
            onDrag = { amount ->
                dragOffset = (dragOffset + amount).coerceAtLeast(0f)
            },
            onDragEnd = settlePanel
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .panelDragArea(
                    onDrag = { amount ->
                        dragOffset = (dragOffset + amount).coerceAtLeast(0f)
                    },
                    onDragEnd = settlePanel
                )
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "上传详情",
                color = colors.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            WashIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = "关闭",
                onClick = onDismissRequest,
                bordered = false,
                size = 32.dp,
                tint = colors.textSecondary
            )
        }
        Spacer(Modifier.height(8.dp))
        CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            dragAtTop.value = scrollState.value == 0
                        }
                    }
                    .verticalScroll(scrollState)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp)
            ) {
                DetailBody(log = log, accent = accent)
            }
        }
    }
}

/**
 * 可拖拽区域：跟随手指垂直位移并在松手时回调
 * @param onDrag 拖动位移回调（像素）
 * @param onDragEnd 拖动结束回调
 */
private fun Modifier.panelDragArea(
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit
): Modifier = pointerInput(Unit) {
    detectVerticalDragGestures(
        onVerticalDrag = { change, dragAmount ->
            change.consume()
            onDrag(dragAmount)
        },
        onDragEnd = onDragEnd,
        onDragCancel = onDragEnd
    )
}

/**
 * 弹框顶部拖动条，支持下滑关闭
 * @param onDrag 拖动位移回调（像素）
 * @param onDragEnd 拖动结束回调
 */
@Composable
private fun DetailHandle(onDrag: (Float) -> Unit, onDragEnd: () -> Unit) {
    val colors = LocalAppColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .panelDragArea(onDrag = onDrag, onDragEnd = onDragEnd),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 38.dp, height = 4.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.lineStrong)
        )
    }
}

/**
 * 详情弹框正文
 * @param log 上传日志
 * @param accent 成功 / 失败语义色
 */
@Composable
private fun DetailBody(log: UploadLog, accent: Color) {
    val colors = LocalAppColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = logTriggerLabel(log.trigger),
            color = colors.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.width(8.dp))
        StatusPill(
            text = if (log.success) "成功" else "失败",
            color = accent,
            showDot = false
        )
    }
    Spacer(Modifier.height(6.dp))
    val code = log.httpCode?.let { "HTTP $it" } ?: "HTTP --"
    Text(
        text = "${formatTime(log.timestamp)} · $code · ${log.durationMs}ms",
        color = colors.textSecondary,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        style = TextStyle(lineBreak = LineBreak.Simple)
    )
    if (!log.success && log.message.isNotBlank()) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = log.message,
            color = colors.dangerText,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            style = TextStyle(lineBreak = LineBreak.Simple)
        )
    }
    Spacer(Modifier.height(14.dp))
    LabeledBlock(title = "请求 JSON", text = log.payload.ifBlank { "--" })
    if (log.response.isNotBlank()) {
        Spacer(Modifier.height(10.dp))
        LabeledBlock(title = "响应内容", text = log.response)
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
            MonoText(
                text = text.take(3000),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            )
        }
    }
}
