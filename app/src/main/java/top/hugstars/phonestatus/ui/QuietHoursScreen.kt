package top.hugstars.phonestatus.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import top.hugstars.phonestatus.config.ChineseWorkCalendar
import top.hugstars.phonestatus.config.CollectItem
import top.hugstars.phonestatus.config.QuietConfig
import top.hugstars.phonestatus.config.QuietDayMode
import top.hugstars.phonestatus.config.QuietRule
import java.util.Locale

/** 周几显示标签，索引 0=周一 … 6=周日 */
private val DAY_LABELS = listOf("一", "二", "三", "四", "五", "六", "日")

/**
 * 静默时段配置页：全局规则与单项规则
 * @param quietConfig 当前静默配置
 * @param onSave 保存配置回调
 * @param onBack 返回上一页
 */
@Composable
fun QuietHoursScreen(
    quietConfig: QuietConfig,
    onSave: (QuietConfig) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAppColors.current
    var draft by remember(quietConfig) { mutableStateOf(quietConfig) }
    var error by remember { mutableStateOf<String?>(null) }
    val blockedNow = CollectItem.values().filter {
        draft.isItemBlocked(it, System.currentTimeMillis())
    }
    BackHandler(onBack = onBack)
    WashPageScaffold(
        title = "静默时段",
        onBack = onBack
    ) { topPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = topPadding,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                WashCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    WashCardHeader(title = "采集静默时段")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "静默时段内自动定时采集会跳过对应项目；全局规则与单项规则叠加生效，" +
                            "手动上传不受静默限制。支持按周几、法定工作日与法定节假日设置" +
                            "（内置 ${ChineseWorkCalendar.SUPPORTED_YEARS} 年放假调休日历）。",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (blockedNow.isEmpty()) {
                            "当前状态：未处于静默时段"
                        } else {
                            "当前静默：${blockedNow.joinToString("、") { it.title }}"
                        },
                        color = if (blockedNow.isEmpty()) colors.textSecondary else colors.accentText,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            item {
                SectionHeader(
                    title = "全局规则",
                    subtitle = "对所有采集项生效"
                )
            }
            item {
                QuietRuleEditor(
                    title = "全部采集项",
                    rule = draft.global,
                    onChange = {
                        draft = draft.copy(global = it)
                        error = null
                    }
                )
            }
            item {
                SectionHeader(
                    title = "单项规则",
                    subtitle = "在全局规则之外，对单个采集项额外生效"
                )
            }
            items(CollectItem.values().toList(), key = { it.key }) { item ->
                QuietRuleEditor(
                    title = item.title,
                    detail = item.description,
                    rule = draft.ruleFor(item),
                    onChange = {
                        draft = draft.withItemRule(item, it)
                        error = null
                    }
                )
            }
            item {
                if (error != null) {
                    Text(
                        text = error ?: "",
                        color = colors.dangerText,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(8.dp))
                }
                WashButton(
                    text = "保存静默设置",
                    onClick = {
                        val message = validateQuietConfig(draft)
                        if (message != null) {
                            error = message
                        } else {
                            error = null
                            onSave(draft)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    variant = WashButtonVariant.PRIMARY
                )
            }
        }
    }
}

/**
 * 单条静默规则编辑卡片
 * @param title 规则名称
 * @param rule 当前规则
 * @param onChange 规则变更回调
 * @param detail 未启用时显示的说明
 */
@Composable
private fun QuietRuleEditor(
    title: String,
    rule: QuietRule,
    onChange: (QuietRule) -> Unit,
    detail: String? = null
) {
    val colors = LocalAppColors.current
    WashCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                val dayText = if (rule.dayMode == QuietDayMode.WEEK) {
                    formatDays(rule.daysMask)
                } else {
                    rule.dayMode.label
                }
                val summary = if (rule.enabled) {
                    "${formatMinute(rule.startMinute)}–${formatMinute(rule.endMinute)} · $dayText"
                } else {
                    detail ?: "未启用"
                }
                Text(
                    text = summary,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            WashSwitch(
                checked = rule.enabled,
                onCheckedChange = { onChange(rule.copy(enabled = it)) }
            )
        }
        if (rule.enabled) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TimeField(
                    label = "开始时间",
                    minute = rule.startMinute,
                    modifier = Modifier.weight(1f),
                    onPick = { onChange(rule.copy(startMinute = it)) }
                )
                TimeField(
                    label = "结束时间",
                    minute = rule.endMinute,
                    modifier = Modifier.weight(1f),
                    onPick = { onChange(rule.copy(endMinute = it)) }
                )
            }
            if (rule.startMinute == rule.endMinute) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "开始与结束时间不能相同",
                    color = colors.dangerText,
                    fontSize = 11.sp
                )
            }
            Spacer(Modifier.height(12.dp))
            WashFieldLabel("日期类型")
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                QuietDayMode.values().forEach { mode ->
                    WashChip(
                        text = mode.label,
                        selected = rule.dayMode == mode,
                        onClick = { onChange(rule.copy(dayMode = mode)) },
                        compact = true
                    )
                }
            }
            if (rule.dayMode == QuietDayMode.WEEK) {
                Spacer(Modifier.height(12.dp))
                WashFieldLabel("重复日期")
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WashChip(
                        text = "每天",
                        selected = rule.daysMask == QuietRule.ALL_DAYS,
                        onClick = { onChange(rule.copy(daysMask = QuietRule.ALL_DAYS)) },
                        compact = true
                    )
                    WashChip(
                        text = "工作日",
                        selected = rule.daysMask == QuietRule.WORKDAYS,
                        onClick = { onChange(rule.copy(daysMask = QuietRule.WORKDAYS)) },
                        compact = true
                    )
                    WashChip(
                        text = "周末",
                        selected = rule.daysMask == QuietRule.WEEKEND,
                        onClick = { onChange(rule.copy(daysMask = QuietRule.WEEKEND)) },
                        compact = true
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DAY_LABELS.forEachIndexed { index, label ->
                        val bit = 1 shl index
                        val selected = rule.daysMask and bit != 0
                        WashChip(
                            text = label,
                            selected = selected,
                            onClick = {
                                val nextMask = if (selected) {
                                    rule.daysMask and bit.inv()
                                } else {
                                    rule.daysMask or bit
                                }
                                onChange(rule.copy(daysMask = nextMask))
                            },
                            compact = true
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(8.dp))
                val dayModeHint = when (rule.dayMode) {
                    QuietDayMode.STATUTORY_WORKDAY ->
                        "按内置 ${ChineseWorkCalendar.SUPPORTED_YEARS} 年日历：法定放假日不生效，" +
                            "调休上班的周末按工作日生效。"
                    QuietDayMode.STATUTORY_HOLIDAY ->
                        "按内置 ${ChineseWorkCalendar.SUPPORTED_YEARS} 年日历：周末与法定节假日生效，" +
                            "调休上班日不生效。"
                    else -> ""
                }
                Text(
                    text = "$dayModeHint 超出内置年份时按周一至周五为工作日判断。",
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "结束时间早于开始时间时按跨午夜处理，例如 22:00–08:00。",
                color = colors.textSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
    }
}

/**
 * 时间选择字段：小时与分钟两个 WashUI 风格下拉选择框
 * @param label 字段标题
 * @param minute 当前分钟数（0..1439）
 * @param onPick 选择完成回调
 * @param modifier 外层修饰
 */
@Composable
private fun TimeField(
    label: String,
    minute: Int,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val hour = minute / 60
    val minuteOfHour = minute % 60
    val minuteOptions = remember(minuteOfHour) {
        ((0..55 step 5) + minuteOfHour).distinct().sorted()
    }
    Column(modifier = modifier) {
        WashFieldLabel(label)
        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TimeDropdown(
                value = hour,
                options = (0..23).toList(),
                modifier = Modifier.weight(1f),
                onSelect = { onPick(it * 60 + minuteOfHour) }
            )
            Text(
                text = ":",
                color = colors.textSecondary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            TimeDropdown(
                value = minuteOfHour,
                options = minuteOptions,
                modifier = Modifier.weight(1f),
                onSelect = { onPick(hour * 60 + it) }
            )
        }
    }
}

/**
 * 下拉选择框（WashUI 字段风格）
 * @param value 当前数值
 * @param options 可选项
 * @param onSelect 选择回调
 * @param modifier 外层修饰
 */
@Composable
private fun TimeDropdown(
    value: Int,
    options: List<Int>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    val density = LocalDensity.current
    val popupPositionProvider = remember(density) {
        val gap = with(density) { 4.dp.roundToPx() }
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val x = anchorBounds.left.coerceAtMost(
                    (windowSize.width - popupContentSize.width).coerceAtLeast(0)
                ).coerceAtLeast(0)
                val below = anchorBounds.bottom + gap
                val y = if (below + popupContentSize.height <= windowSize.height) {
                    below
                } else {
                    (anchorBounds.top - popupContentSize.height - gap).coerceAtLeast(0)
                }
                return IntOffset(x, y)
            }
        }
    }
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(shape)
                .background(colors.field)
                .border(1.dp, colors.line, shape)
                .clickable { expanded = !expanded }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = String.format(Locale.US, "%02d", value),
                color = colors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) {
                    Icons.Outlined.ExpandLess
                } else {
                    Icons.Outlined.ExpandMore
                },
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(15.dp)
            )
        }
        if (expanded) {
            Popup(
                popupPositionProvider = popupPositionProvider,
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true)
            ) {
                val listState = rememberLazyListState(
                    initialFirstVisibleItemIndex = (options.indexOf(value) - 2).coerceAtLeast(0)
                )
                val popupShape = RoundedCornerShape(12.dp)
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .width(84.dp)
                        .heightIn(max = 220.dp)
                        .shadow(
                            elevation = 3.dp,
                            shape = popupShape,
                            clip = false,
                            ambientColor = Color.Black.copy(alpha = 0.08f),
                            spotColor = Color.Black.copy(alpha = 0.16f)
                        )
                        .clip(popupShape)
                        .background(colors.dialog)
                        .border(1.dp, colors.line, popupShape)
                        .padding(3.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    items(options) { option ->
                        val selected = option == value
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (selected) colors.highlight else Color.Transparent)
                                .clickable {
                                    onSelect(option)
                                    expanded = false
                                }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d", option),
                                color = if (selected) colors.onHighlight else colors.textPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = if (selected) {
                                    FontWeight.SemiBold
                                } else {
                                    FontWeight.Normal
                                },
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = colors.onHighlight,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 格式化分钟数为 HH:mm
 * @param minute 分钟数
 * @returns 时间文本
 */
private fun formatMinute(minute: Int): String =
    String.format(Locale.US, "%02d:%02d", minute / 60, minute % 60)

/**
 * 格式化周掩码为可读文本
 * @param mask 周掩码
 * @returns 例如「工作日」「周一、周三」
 */
private fun formatDays(mask: Int): String = when {
    mask == 0 -> "未选择日期"
    mask == QuietRule.ALL_DAYS -> "每天"
    mask == QuietRule.WORKDAYS -> "工作日"
    mask == QuietRule.WEEKEND -> "周末"
    else -> DAY_LABELS.mapIndexedNotNull { index, label ->
        if (mask and (1 shl index) != 0) "周$label" else null
    }.joinToString("、")
}

/**
 * 校验静默配置，返回第一条错误
 * @param config 待保存配置
 * @returns 错误提示，合法返回 null
 */
private fun validateQuietConfig(config: QuietConfig): String? {
    fun check(label: String, rule: QuietRule): String? {
        if (!rule.enabled) return null
        if (rule.startMinute == rule.endMinute) return "$label：开始时间与结束时间不能相同"
        if (rule.dayMode == QuietDayMode.WEEK && rule.daysMask == 0) {
            return "$label：至少选择一天"
        }
        return null
    }

    check("全部采集项", config.global)?.let { return it }
    for (item in CollectItem.values()) {
        check(item.title, config.ruleFor(item))?.let { return it }
    }
    return null
}
