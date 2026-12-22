package top.hugstars.phonestatus.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import top.hugstars.phonestatus.config.ThemeMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 纯色画布背景，对应 WashUI 的 --wa_color_canvas
 * @param content 页面内容
 */
@Composable
fun WashCanvas(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalAppColors.current.canvas),
        content = content
    )
}

/**
 * WashUI 风格卡片：24dp 圆角、表面底色与细边框
 * @param modifier 外层修饰
 * @param onClick 可选点击事件
 * @param contentPadding 内边距
 * @param frosted 是否使用毛玻璃底色
 * @param content 卡片内容
 */
@Composable
fun WashCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    frosted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(24.dp)
    val base = modifier
        .clip(shape)
        .background(if (frosted) colors.glass else colors.surface)
        .border(1.dp, if (frosted) colors.line else colors.border, shape)
    val clickable = if (onClick != null) base.clickable(onClick = onClick) else base
    Column(modifier = clickable.padding(contentPadding), content = content)
}

/**
 * 卡片标题，标题前带 WashUI 标志性的圆角竖条
 * @param title 标题
 * @param modifier 外层修饰
 * @param trailing 右侧内容
 */
@Composable
fun WashCardHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val colors = LocalAppColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(15.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(colors.textSecondary)
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = title,
            color = colors.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) trailing()
    }
}

/**
 * 分组标题
 * @param title 标题
 * @param subtitle 可选说明
 * @param trailing 右侧内容
 */
@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 22.sp
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }
        if (trailing != null) trailing()
    }
}

/** 细分隔线，对应 --wa_color_line */
@Composable
fun WashDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(LocalAppColors.current.line)
    )
}

/**
 * 左侧色条提示面板，对应 WashUI AppPanel 的 tone 样式
 * @param tone 色条与强调色
 * @param modifier 外层修饰
 * @param onClick 可选点击事件
 * @param content 面板内容
 */
@Composable
fun WashPanel(
    tone: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(16.dp)
    val base = modifier
        .height(IntrinsicSize.Min)
        .clip(shape)
        .background(colors.surface)
        .border(1.dp, colors.line, shape)
    val clickable = if (onClick != null) base.clickable(onClick = onClick) else base
    Row(modifier = clickable, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(tone)
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * 图标底座：8dp 圆角与低透明度语义底色
 * @param icon 图标
 * @param tint 图标颜色
 * @param size 底座尺寸
 * @param modifier 外层修饰
 */
@Composable
fun IconTile(
    icon: ImageVector,
    tint: Color,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = if (tint == colors.textFaint) 0.06f else 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.5f)
        )
    }
}

/**
 * 顶栏 / 行内图标按钮
 * @param icon 图标
 * @param contentDescription 无障碍描述
 * @param onClick 点击回调
 * @param modifier 外层修饰
 * @param tint 图标颜色
 * @param bordered 是否显示表面底色与细边框
 * @param size 按钮尺寸
 */
@Composable
fun WashIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    bordered: Boolean = true,
    size: Dp = 36.dp
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (bordered) colors.surface else Color.Transparent)
            .then(if (bordered) Modifier.border(1.dp, colors.line, shape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint ?: colors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * 状态胶囊
 * @param text 文案
 * @param color 语义色
 * @param showDot 是否显示圆点
 */
@Composable
fun StatusPill(text: String, color: Color, showDot: Boolean = true) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(color.copy(alpha = if (colors.isDark) 0.16f else 0.12f))
            .border(1.dp, color.copy(alpha = 0.22f), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 15.sp,
            maxLines = 1
        )
    }
}

/**
 * WashUI 风格开关：黑白高亮轨道与弹性滑块
 * @param checked 是否开启
 * @param onCheckedChange 状态变更回调
 * @param modifier 外层修饰
 * @param enabled 是否可用
 */
@Composable
fun WashSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalAppColors.current
    val track by animateColorAsState(
        targetValue = if (checked) colors.highlight else colors.active,
        label = "wash_switch_track"
    )
    val border by animateColorAsState(
        targetValue = if (checked) Color.Transparent else colors.textTertiary,
        label = "wash_switch_border"
    )
    val thumb by animateColorAsState(
        targetValue = if (checked) colors.onHighlight else colors.textTertiary,
        label = "wash_switch_thumb"
    )
    val offset by animateDpAsState(
        targetValue = if (checked) 20.5.dp else 3.5.dp,
        label = "wash_switch_offset"
    )
    val scale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.667f,
        label = "wash_switch_scale"
    )
    Box(
        modifier = modifier
            .size(width = 48.dp, height = 36.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .alpha(if (enabled) 1f else 0.45f),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 27.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(track)
                .border(2.dp, border, RoundedCornerShape(999.dp))
        ) {
            Box(
                modifier = Modifier
                    .padding(start = offset)
                    .align(Alignment.CenterStart)
                    .size(20.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .shadow(2.dp, CircleShape, clip = false)
                    .background(thumb, CircleShape)
            )
        }
    }
}

/** 按钮视觉变体 */
enum class WashButtonVariant { PRIMARY, SOFT, LINE, DANGER }

/** 按钮尺寸 */
enum class WashButtonSize { MD, SM }

/**
 * WashUI 胶囊按钮
 * @param text 按钮文案
 * @param onClick 点击回调
 * @param modifier 外层修饰
 * @param variant 视觉变体
 * @param size 尺寸
 * @param enabled 是否可用
 * @param loading 是否显示加载中
 * @param icon 可选图标
 */
@Composable
fun WashButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: WashButtonVariant = WashButtonVariant.SOFT,
    size: WashButtonSize = WashButtonSize.MD,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(999.dp)
    val small = size == WashButtonSize.SM
    val background = when (variant) {
        WashButtonVariant.PRIMARY -> colors.highlight
        WashButtonVariant.SOFT -> colors.soft
        WashButtonVariant.LINE -> Color.Transparent
        WashButtonVariant.DANGER -> colors.dangerSoft
    }
    val contentColor = when (variant) {
        WashButtonVariant.PRIMARY -> colors.onHighlight
        WashButtonVariant.SOFT -> colors.textPrimary
        WashButtonVariant.LINE -> colors.textPrimary
        WashButtonVariant.DANGER -> colors.dangerText
    }
    Row(
        modifier = modifier
            .height(if (small) 32.dp else 40.dp)
            .alpha(if (enabled && !loading) 1f else 0.4f)
            .clip(shape)
            .background(background)
            .then(if (variant == WashButtonVariant.LINE) Modifier.border(1.dp, colors.line, shape) else Modifier)
            .clickable(enabled = enabled && !loading, onClick = onClick)
            .padding(horizontal = if (small) 14.dp else 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(15.dp),
                color = contentColor,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(6.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(if (small) 15.dp else 17.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = contentColor,
            fontSize = if (small) 13.sp else 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

/**
 * WashUI 胶囊标签，可用于预设、筛选项
 * @param text 文案
 * @param selected 是否选中
 * @param onClick 点击回调
 * @param modifier 外层修饰
 * @param icon 可选图标
 * @param compact 是否使用紧凑高度
 */
@Composable
fun WashChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    compact: Boolean = false
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .height(if (compact) 28.dp else 34.dp)
            .clip(shape)
            .background(if (selected) colors.highlight else colors.surface)
            .border(1.dp, if (selected) colors.highlight else colors.line, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 10.dp else 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.onHighlight else colors.textSecondary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            color = if (selected) colors.onHighlight else colors.textSecondary,
            fontSize = if (compact) 12.sp else 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

/**
 * 字段标签
 * @param text 标签文案
 */
@Composable
fun WashFieldLabel(text: String) {
    Text(
        text = text,
        color = LocalAppColors.current.textSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 18.sp
    )
}

/**
 * WashUI 风格输入框：8dp 圆角、浅灰底、聚焦描边与 3dp 焦点环
 * @param value 当前文本
 * @param onValueChange 文本变化回调
 * @param modifier 外层修饰
 * @param placeholder 占位文案
 * @param singleLine 是否单行
 * @param maxLines 最大行数
 * @param keyboardOptions 键盘配置
 * @param isError 是否错误状态
 */
@Composable
fun WashInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 3,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    isError: Boolean = false
) {
    val colors = LocalAppColors.current
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    val borderColor = when {
        isError -> colors.danger
        focused -> colors.textPrimary
        else -> colors.line
    }
    val ringColor = if (isError) colors.dangerSoft else colors.focusRing
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .then(if (focused) Modifier.washFocusRing(ringColor) else Modifier)
            .clip(shape)
            .background(colors.field)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 12.dp, vertical = if (singleLine) 0.dp else 10.dp),
        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused },
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else maxLines,
            textStyle = TextStyle(
                color = colors.textPrimary,
                fontSize = 14.sp,
                lineHeight = 21.sp
            ),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = keyboardOptions,
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = colors.textTertiary,
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            maxLines = maxLines
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

/** 在输入框外侧绘制 3dp 焦点环，对应 WashUI 的 focus box-shadow */
private fun Modifier.washFocusRing(color: Color): Modifier = drawBehind {
    val stroke = 3.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(-stroke / 2f, -stroke / 2f),
        size = Size(size.width + stroke, size.height + stroke),
        cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx()),
        style = Stroke(stroke)
    )
}

/**
 * 统计小方块，对应 WashUI AppStat
 * @param label 标签
 * @param value 数值
 * @param color 数值颜色
 * @param modifier 外层修饰
 * @param compact 是否紧凑
 */
@Composable
fun WashStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = LocalAppColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.soft)
            .padding(
                horizontal = if (compact) 8.dp else 12.dp,
                vertical = if (compact) 9.dp else 11.dp
            )
    ) {
        Text(
            text = label,
            color = colors.textTertiary,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = color,
            fontSize = if (compact) 16.sp else 18.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = if (compact) 21.sp else 24.sp,
            maxLines = 1
        )
    }
}

/**
 * WashUI 风格弹窗
 * @param title 标题
 * @param message 正文
 * @param confirmLabel 确认按钮文案
 * @param onConfirm 确认回调
 * @param onDismiss 取消 / 关闭回调
 * @param dismissLabel 取消按钮文案
 * @param confirmVariant 确认按钮变体
 */
@Composable
fun WashDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "取消",
    confirmVariant: WashButtonVariant = WashButtonVariant.PRIMARY
) {
    val colors = LocalAppColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 24.sp
            )
        },
        text = {
            Text(
                text = message,
                color = colors.textSecondary,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            )
        },
        confirmButton = {
            WashButton(
                text = confirmLabel,
                onClick = onConfirm,
                variant = confirmVariant,
                size = WashButtonSize.SM
            )
        },
        dismissButton = {
            WashButton(
                text = dismissLabel,
                onClick = onDismiss,
                variant = WashButtonVariant.SOFT,
                size = WashButtonSize.SM
            )
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = colors.dialog,
        tonalElevation = 0.dp,
        properties = DialogProperties()
    )
}

/** 底部导航页签 */
enum class MainTab(val label: String, val icon: ImageVector) {
    DASHBOARD("状态", Icons.Outlined.Dashboard),
    LOGS("日志", Icons.AutoMirrored.Outlined.ReceiptLong),
    SETTINGS("设置", Icons.Outlined.Tune)
}

/**
 * WashUI 移动端悬浮胶囊底部导航
 * @param selected 当前选中页
 * @param onSelect 切换回调
 */
@Composable
fun BottomNav(selected: MainTab, onSelect: (MainTab) -> Unit) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .shadow(10.dp, shape, clip = false)
            .clip(shape)
            .background(colors.surface.copy(alpha = 0.96f))
            .border(1.dp, colors.line, shape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MainTab.values().forEach { tab ->
            val active = tab == selected
            val background by animateColorAsState(
                targetValue = if (active) colors.navActive else Color.Transparent,
                label = "nav_item_bg"
            )
            val tint by animateColorAsState(
                targetValue = if (active) colors.onNavActive else colors.textSecondary,
                label = "nav_item_tint"
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(shape)
                    .background(background)
                    .clickable { onSelect(tab) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tab.label,
                    color = tint,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 单行键值展示
 * @param label 左侧标签
 * @param value 右侧值
 */
@Composable
fun KeyValueRow(label: String, value: String) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = colors.textSecondary,
            fontSize = 12.sp,
            lineHeight = 19.sp,
            modifier = Modifier.width(86.dp)
        )
        Text(
            text = value,
            color = colors.textPrimary,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * 根据主题模式返回对应的顶栏图标
 * @param mode 主题模式
 * @returns 主题图标
 */
fun themeModeIcon(mode: ThemeMode): ImageVector = when (mode) {
    ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
    ThemeMode.LIGHT -> Icons.Outlined.LightMode
    ThemeMode.DARK -> Icons.Outlined.DarkMode
}

/**
 * 时间文本格式化
 * @param timestamp 毫秒时间戳
 * @param withDate 是否带日期
 * @returns 本地时间字符串
 */
fun formatTime(timestamp: Long, withDate: Boolean = true): String {
    if (timestamp <= 0L) return "--"
    val pattern = if (withDate) "MM-dd HH:mm:ss" else "HH:mm:ss"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timestamp))
}

/**
 * 等宽小字文本（用于 JSON）
 * @param text 文本内容
 * @param modifier 外层修饰
 */
@Composable
fun MonoText(text: String, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Text(
        text = text,
        color = colors.textSecondary,
        fontSize = 11.sp,
        lineHeight = 17.sp,
        fontFamily = FontFamily.Monospace,
        modifier = modifier
    )
}
