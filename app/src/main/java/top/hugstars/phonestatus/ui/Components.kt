package top.hugstars.phonestatus.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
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
 * 顶部固定毛玻璃标题栏，背景延伸到状态栏区域
 * @param title 页面标题
 * @param subtitle 页面副标题
 * @param modifier 外层修饰
 * @param onBack 可选的返回回调，设置后在标题左侧显示返回按钮
 * @param actions 右侧操作按钮
 */
@Composable
fun WashTopBar(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null
) {
    val colors = LocalAppColors.current
    val backdrop = LocalWashBackdrop.current
    val regionId = remember { Any() }
    DisposableEffect(backdrop, regionId) {
        onDispose { backdrop?.remove(regionId) }
    }
    val boundsTracker = if (backdrop != null) {
        Modifier.onGloballyPositioned { coordinates ->
            backdrop.update(regionId, coordinates.boundsInRoot(), 0f)
        }
    } else {
        Modifier
    }
    // 使用页面整体背景色做半透明遮罩：未滚动时与画布融为一体，滚动时由模糊层透出内容
    val canvasBrush = Brush.verticalGradient(
        listOf(
            colors.canvas.copy(alpha = 0.84f),
            colors.canvas.copy(alpha = 0.66f)
        )
    )
    Column(
        modifier = modifier
            .then(boundsTracker)
            .fillMaxWidth()
            .background(canvasBrush)
            .statusBarsPadding()
            .padding(start = 14.dp, end = 10.dp, top = 9.dp, bottom = 9.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                WashIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "返回",
                    onClick = onBack,
                    size = 36.dp,
                    tint = colors.textPrimary
                )
                Spacer(Modifier.width(10.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 26.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = subtitle,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (actions != null) {
                Spacer(Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    content = actions
                )
            }
        }
    }
}

/**
 * 沉浸式页面骨架：固定毛玻璃标题栏覆盖在滚动内容之上
 * @param title 页面标题
 * @param subtitle 页面副标题
 * @param onBack 可选的返回回调，设置后在标题左侧显示返回按钮
 * @param actions 右侧操作按钮
 * @param content 页面内容，参数为内容顶部需要留出的内边距
 */
@Composable
fun WashPageScaffold(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable (topPadding: Dp) -> Unit
) {
    val density = LocalDensity.current
    val statusTop = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
    var headerHeightPx by remember { mutableStateOf(0) }
    val headerHeight = if (headerHeightPx > 0) {
        with(density) { headerHeightPx.toDp() }
    } else {
        // 标题栏内容区固定 44dp + 上下各 9dp 内边距，与所有页面保持同一高度
        statusTop + 62.dp
    }
    Box(Modifier.fillMaxSize()) {
        WashBlurLayer(state = LocalWashBackdrop.current, modifier = Modifier.fillMaxSize()) {
            content(headerHeight + 14.dp)
        }
        WashTopBar(
            title = title,
            subtitle = subtitle,
            onBack = onBack,
            actions = actions,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { headerHeightPx = it.height }
        )
    }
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

/**
 * 细分隔线，对应 --wa_color_line
 * @param modifier 外层修饰
 */
@Composable
fun WashDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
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
    size: Dp = 36.dp,
    loading: Boolean = false
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (bordered) colors.surface else Color.Transparent)
            .then(if (bordered) Modifier.border(1.dp, colors.border, shape) else Modifier)
            .clickable(enabled = !loading, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = tint ?: colors.textSecondary,
                strokeWidth = 2.dp
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint ?: colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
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
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(width = 48.dp, height = 36.dp)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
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
                lineHeight = 21.sp,
                lineBreak = LineBreak.Simple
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
 * @param selected 是否处于选中状态
 * @param onClick 可选点击事件
 */
@Composable
fun WashStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val colors = LocalAppColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) colors.highlight else colors.soft)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(
                horizontal = if (compact) 8.dp else 12.dp,
                vertical = if (compact) 9.dp else 11.dp
            )
    ) {
        Text(
            text = label,
            color = if (selected) {
                colors.onHighlight.copy(alpha = 0.72f)
            } else {
                colors.textTertiary
            },
            fontSize = 11.sp,
            lineHeight = 15.sp,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = if (selected) colors.onHighlight else color,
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

/** 页签 / 分段控件选项 */
@Immutable
data class WashTabOption(val label: String, val icon: ImageVector? = null)

/**
 * 带滑动指示器的 WashUI 分段页签
 * @param options 选项列表
 * @param selectedIndex 当前选中索引
 * @param onSelect 选择回调
 * @param modifier 外层修饰
 * @param height 内容高度
 * @param compact 是否紧凑字号与图标
 * @param containerColor 容器背景色，默认使用语义软底色
 * @param containerBrush 容器渐变背景，设置后优先于 containerColor
 * @param borderColor 容器描边色，默认使用细分隔线色
 */
@Composable
fun WashSlidingTabs(
    options: List<WashTabOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp,
    compact: Boolean = true,
    containerColor: Color? = null,
    containerBrush: Brush? = null,
    borderColor: Color? = null
) {
    if (options.isEmpty()) return
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(999.dp)
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val pad = if (compact) 4.dp else 8.dp
    val gap = if (compact) 4.dp else 8.dp
    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (containerBrush != null) {
                    Modifier.background(containerBrush)
                } else {
                    Modifier.background(containerColor ?: colors.soft)
                }
            )
            .border(1.dp, borderColor ?: colors.line, shape)
            .padding(pad)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val itemWidth = (maxWidth - gap * (options.size - 1)) / options.size
            val offset by animateDpAsState(
                targetValue = (itemWidth + gap) * safeIndex,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                label = "wash_tab_indicator_offset"
            )
            Box(
                modifier = Modifier
                    .offset(x = offset)
                    .width(itemWidth)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(colors.highlight)
            )
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                options.forEachIndexed { index, option ->
                    val active = index == safeIndex
                    val tint by animateColorAsState(
                        targetValue = if (active) colors.onHighlight else colors.textSecondary,
                        label = "wash_tab_tint"
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(shape)
                            .clickable { onSelect(index) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (option.icon != null) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(if (compact) 15.dp else 18.dp)
                            )
                            Spacer(Modifier.width(if (compact) 4.dp else 6.dp))
                        }
                        Text(
                            text = option.label,
                            color = tint,
                            fontSize = if (compact) 12.sp else 14.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/** 底部导航页签 */
enum class MainTab(val label: String, val icon: ImageVector) {
    DASHBOARD("状态", Icons.Outlined.Dashboard),
    LOGS("日志", Icons.AutoMirrored.Outlined.ReceiptLong),
    RUNTIME("运行", Icons.Outlined.Memory),
    SETTINGS("设置", Icons.Outlined.Tune)
}

/**
 * WashUI 移动端悬浮胶囊底部导航：无阴影、半透明磨砂背景、滑动指示器
 * @param selected 当前选中页
 * @param onSelect 切换回调
 */
@Composable
fun BottomNav(selected: MainTab, onSelect: (MainTab) -> Unit) {
    val colors = LocalAppColors.current
    val tabs = MainTab.values()
    val options = remember {
        tabs.map { WashTabOption(label = it.label, icon = it.icon) }
    }
    val backdrop = LocalWashBackdrop.current
    val regionId = remember { Any() }
    DisposableEffect(backdrop, regionId) {
        onDispose { backdrop?.remove(regionId) }
    }
    val glassBrush = Brush.verticalGradient(
        listOf(
            colors.glass.copy(alpha = 0.70f),
            colors.glass.copy(alpha = 0.52f)
        )
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coordinates ->
                    val bounds = coordinates.boundsInRoot()
                    backdrop?.update(regionId, bounds, bounds.height / 2f)
                }
        ) {
            WashSlidingTabs(
                options = options,
                selectedIndex = selected.ordinal,
                onSelect = { onSelect(tabs[it]) },
                modifier = Modifier.fillMaxWidth(),
                height = 40.dp,
                compact = false,
                containerBrush = glassBrush,
                borderColor = colors.border
            )
        }
    }
}

/**
 * 单行键值展示
 * @param label 左侧标签
 * @param value 右侧值
 * @param valueColor 右侧文字颜色，默认使用正文色
 * @param onClick 可选点击事件
 * @param breakAll 是否在任意字符处换行（用于长 URL，近似 word-break: break-all）
 * @param horizontalPadding 行内水平留白；点击区域与反馈仍覆盖整行宽度
 */
@Composable
fun KeyValueRow(
    label: String,
    value: String,
    valueColor: Color? = null,
    onClick: (() -> Unit)? = null,
    breakAll: Boolean = false,
    horizontalPadding: Dp = 0.dp
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(
                horizontal = horizontalPadding,
                vertical = if (onClick != null) 6.dp else 4.dp
            ),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = colors.textSecondary,
            fontSize = 12.sp,
            lineHeight = 19.sp,
            style = TextStyle(lineBreak = LineBreak.Simple),
            modifier = Modifier.width(86.dp)
        )
        Text(
            text = if (breakAll) value.withBreakAll() else value,
            color = valueColor ?: colors.textPrimary,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            style = TextStyle(lineBreak = LineBreak.Simple),
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * 在每个字符之间插入零宽空格，提供任意位置换行机会
 * @returns 可在任意字符处断行的文本
 */
private fun String.withBreakAll(): String {
    if (length <= 1) return this
    val builder = StringBuilder(length * 2 - 1)
    forEachIndexed { index, ch ->
        if (index > 0) builder.append('\u200B')
        builder.append(ch)
    }
    return builder.toString()
}

/**
 * 时间线左侧时间列：日期在上、时间在下，右对齐并优先展示发生时间
 * @param timestamp 毫秒时间戳
 * @param modifier 外层修饰
 */
@Composable
fun TimelineTime(timestamp: Long, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val fullTime = formatTime(timestamp)
    Column(
        modifier = modifier.width(56.dp),
        horizontalAlignment = Alignment.End
    ) {
        Text(
            text = fullTime.substringBefore(' '),
            color = colors.textTertiary,
            fontSize = 10.sp,
            lineHeight = 14.sp,
            maxLines = 1,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        Text(
            text = formatTime(timestamp, withDate = false),
            color = colors.textPrimary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

/**
 * 拼接式时间线卡片的单个分段：首段上圆角、末段下圆角，中间段保持直边
 * @param isFirst 是否卡片首段
 * @param isLast 是否卡片末段
 * @param colors 当前主题配色
 * @returns 带裁剪、表面底色与卡片描边的修饰符
 */
internal fun Modifier.timelineCardSegment(
    isFirst: Boolean,
    isLast: Boolean,
    colors: AppColors
): Modifier {
    val shape = when {
        isFirst && isLast -> RoundedCornerShape(24.dp)
        isFirst -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        isLast -> RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
        else -> RectangleShape
    }
    return this
        .clip(shape)
        .drawBehind {
            val corner = 24.dp.toPx()
            val topExt = if (isFirst) 0f else corner
            val bottomExt = if (isLast) 0f else corner
            clipRect(0f, 0f, size.width, size.height) {
                drawRoundRect(
                    color = colors.surface,
                    topLeft = Offset(0f, -topExt),
                    size = Size(size.width, size.height + topExt + bottomExt),
                    cornerRadius = CornerRadius(corner, corner)
                )
            }
        }
        .drawWithContent {
            drawContent()
            val corner = 24.dp.toPx()
            val topExt = if (isFirst) 0f else corner
            val bottomExt = if (isLast) 0f else corner
            val stroke = 1.dp.toPx()
            clipRect(0f, 0f, size.width, size.height) {
                drawRoundRect(
                    color = colors.border,
                    topLeft = Offset(stroke / 2f, -topExt + stroke / 2f),
                    size = Size(
                        size.width - stroke,
                        size.height + topExt + bottomExt - stroke
                    ),
                    cornerRadius = CornerRadius(corner - stroke / 2f, corner - stroke / 2f),
                    style = Stroke(stroke)
                )
            }
        }
}

/**
 * 时间线中轴：根据首尾位置绘制连接线，并在顶部放置结果图标节点
 * @param isFirst 是否首条记录（不绘制上方连线）
 * @param isLast 是否末条记录（不绘制下方连线）
 * @param icon 节点图标
 * @param tint 节点语义色
 * @param modifier 外层修饰，通常需 fillMaxHeight
 */
@Composable
fun TimelineAxis(
    isFirst: Boolean,
    isLast: Boolean,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val nodeSize = 26.dp
    val nodeTop = 9.dp
    Box(
        modifier = modifier
            .width(28.dp)
            .fillMaxHeight()
            .drawBehind {
                val centerX = size.width / 2f
                val centerY = nodeTop.toPx() + nodeSize.toPx() / 2f
                val radius = nodeSize.toPx() / 2f
                val strokeWidth = 1.5.dp.toPx()
                if (!isFirst) {
                    drawLine(
                        color = colors.lineStrong,
                        start = Offset(centerX, 0f),
                        end = Offset(centerX, centerY - radius),
                        strokeWidth = strokeWidth
                    )
                }
                if (!isLast) {
                    drawLine(
                        color = colors.lineStrong,
                        start = Offset(centerX, centerY + radius),
                        end = Offset(centerX, size.height),
                        strokeWidth = strokeWidth
                    )
                }
            }
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = nodeTop)
                .size(nodeSize)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
        }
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
