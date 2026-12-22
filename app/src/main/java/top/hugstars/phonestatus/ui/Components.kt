package top.hugstars.phonestatus.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 渐变底色与氛围光
 * @param content 页面内容
 */
@Composable
fun GradientBackground(content: @Composable BoxScope.() -> Unit) {
    val colors = LocalAppColors.current
    val background = Brush.verticalGradient(
        colors = listOf(colors.bgTop, colors.bgMid, colors.bgBottom)
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = size.width * 0.72f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.accent.copy(alpha = if (colors.isDark) 0.14f else 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.06f),
                    radius = radius
                ),
                radius = radius,
                center = Offset(size.width * 0.92f, size.height * 0.06f)
            )
            val radius2 = size.width * 0.66f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.accentTertiary.copy(alpha = if (colors.isDark) 0.10f else 0.10f), Color.Transparent),
                    center = Offset(size.width * 0.04f, size.height * 0.72f),
                    radius = radius2
                ),
                radius = radius2,
                center = Offset(size.width * 0.04f, size.height * 0.72f)
            )
        }
        content()
    }
}

/**
 * 半透明玻璃感卡片
 * @param modifier 外层修饰
 * @param onClick 可选点击事件
 * @param contentPadding 内边距
 * @param content 卡片内容
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(24.dp)
    val fill = Brush.verticalGradient(
        colors = listOf(
            if (colors.isDark) colors.surfaceStrong else colors.surfaceStrong,
            colors.surface
        )
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(colors.border, colors.borderSoft)
    )
    val base = modifier
        .clip(shape)
        .background(fill)
        .border(1.dp, borderBrush, shape)
    val clickable = if (onClick != null) base.clickable(onClick = onClick) else base
    Column(
        modifier = clickable.padding(contentPadding),
        content = content
    )
}

/**
 * 图标底座
 * @param icon 图标
 * @param tint 图标颜色
 * @param size 底座尺寸
 */
@Composable
fun IconTile(
    icon: ImageVector,
    tint: Color,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(tint.copy(alpha = if (colors.isDark) 0.22f else 0.16f), tint.copy(alpha = 0.06f))
                )
            )
            .border(1.dp, tint.copy(alpha = 0.22f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

/**
 * 状态胶囊
 * @param text 文案
 * @param color 强调色
 * @param showDot 是否显示圆点
 */
@Composable
fun StatusPill(text: String, color: Color, showDot: Boolean = true) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = if (colors.isDark) 0.15f else 0.12f))
            .border(1.dp, color.copy(alpha = 0.26f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * 圆角开关
 * @param checked 当前状态
 * @param onCheckedChange 状态变更回调
 */
@Composable
fun AppSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = LocalAppColors.current
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = colors.accent,
            checkedBorderColor = colors.accent.copy(alpha = 0f),
            uncheckedThumbColor = if (colors.isDark) Color(0xFF9CADC7) else Color(0xFF7B8AA2),
            uncheckedTrackColor = if (colors.isDark) Color(0x33FFFFFF) else Color(0x1F233A66),
            uncheckedBorderColor = colors.border
        )
    )
}

/**
 * 主要渐变按钮
 * @param text 按钮文案
 * @param onClick 点击回调
 * @param modifier 外层修饰
 * @param enabled 是否可用
 * @param loading 是否显示加载中
 * @param icon 可选图标
 */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(16.dp)
    val alpha = if (enabled && !loading) 1f else 0.55f
    val brush = Brush.horizontalGradient(
        listOf(colors.accent.copy(alpha = alpha), colors.accentSecondary.copy(alpha = alpha))
    )
    Row(
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .background(brush)
            .clickable(enabled = enabled && !loading, onClick = onClick)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = colors.onAccent,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.onAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, color = colors.onAccent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

/**
 * 次级描边按钮
 * @param text 按钮文案
 * @param onClick 点击回调
 * @param modifier 外层修饰
 * @param icon 可选图标
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .background(colors.surfaceStrong)
            .border(1.dp, colors.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

/**
 * 分区标题
 * @param title 标题
 * @param subtitle 可选说明
 * @param trailing 右侧操作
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
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = colors.textSecondary, fontSize = 12.sp)
            }
        }
        if (trailing != null) trailing()
    }
}

/**
 * 底部导航
 */
enum class MainTab(val label: String, val icon: ImageVector) {
    DASHBOARD("状态", Icons.Rounded.Dashboard),
    LOGS("日志", Icons.Rounded.ReceiptLong),
    SETTINGS("设置", Icons.Rounded.Tune)
}

/**
 * 底部悬浮导航栏
 * @param selected 当前选中页
 * @param onSelect 切换回调
 */
@Composable
fun BottomNav(selected: MainTab, onSelect: (MainTab) -> Unit) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surfaceStrong)
                .border(1.dp, colors.border, shape)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.values().forEach { tab ->
                val active = tab == selected
                val tint by animateColorAsState(
                    if (active) colors.accent else colors.textSecondary,
                    label = "nav_tint"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (active) colors.accent.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable { onSelect(tab) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(tab.icon, contentDescription = tab.label, tint = tint, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        color = tint,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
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
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(label, color = colors.textSecondary, fontSize = 13.sp, modifier = Modifier.width(84.dp))
        Text(
            text = value,
            color = colors.textPrimary,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
            lineHeight = 19.sp
        )
    }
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
 */
@Composable
fun MonoText(text: String, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Text(
        text = text,
        color = colors.textSecondary,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        fontFamily = FontFamily.Monospace,
        modifier = modifier
    )
}
