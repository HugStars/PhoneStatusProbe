package top.hugstars.phonestatus.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * WashUI 风格应用配色，对应 wash-ui tokens.css 的浅色 / 深色令牌
 */
@Immutable
data class AppColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val dialog: Color,
    val glass: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val textFaint: Color,
    val border: Color,
    val line: Color,
    val lineStrong: Color,
    val soft: Color,
    val hover: Color,
    val active: Color,
    val field: Color,
    val highlight: Color,
    val onHighlight: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val accentText: Color,
    val success: Color,
    val successSoft: Color,
    val successText: Color,
    val warning: Color,
    val warningSoft: Color,
    val warningText: Color,
    val help: Color,
    val helpSoft: Color,
    val helpText: Color,
    val danger: Color,
    val dangerSoft: Color,
    val dangerText: Color,
    val onDanger: Color,
    val focusRing: Color,
    val codeBg: Color,
    val navActive: Color,
    val onNavActive: Color
)

private val LightPalette = AppColors(
    isDark = false,
    canvas = Color(0xFFEEEEEE),
    surface = Color(0xFFF9F9F9),
    dialog = Color(0xFFFFFFFF),
    glass = Color(0xB3FFFFFF),
    textPrimary = Color(0xFF1A1A1A),
    textSecondary = Color(0x99000000),
    textTertiary = Color(0x8A000000),
    textFaint = Color(0x4D000000),
    border = Color(0xFFFFFFFF),
    line = Color(0x12000000),
    lineStrong = Color(0x22000000),
    soft = Color(0x07000000),
    hover = Color(0x09000000),
    active = Color(0x14000000),
    field = Color(0x0D000000),
    highlight = Color(0xFF2B2B2B),
    onHighlight = Color(0xFFFFFFFF),
    accent = Color(0xFF05CFA4),
    onAccent = Color(0xFF0B1F1A),
    accentSoft = Color(0x1F05CFA4),
    accentText = Color(0xFF0A9C7D),
    success = Color(0xFF05CFA4),
    successSoft = Color(0x1F05CFA4),
    successText = Color(0xFF0A9C7D),
    warning = Color(0xFFF59E0B),
    warningSoft = Color(0x24F59E0B),
    warningText = Color(0xFFB45309),
    help = Color(0xFFA855F7),
    helpSoft = Color(0x1FA855F7),
    helpText = Color(0xFF7E22CE),
    danger = Color(0xFFD4380D),
    dangerSoft = Color(0x12D4380D),
    dangerText = Color(0xFFD4380D),
    onDanger = Color(0xFFFFFFFF),
    focusRing = Color(0x20000000),
    codeBg = Color(0xFFEDEDED),
    navActive = Color(0xFF2B2B2B),
    onNavActive = Color(0xFFFFFFFF)
)

private val DarkPalette = AppColors(
    isDark = true,
    canvas = Color(0xFF141414),
    surface = Color(0xFF1E1E1E),
    dialog = Color(0xFF1E1E1E),
    glass = Color(0xB31E1E1E),
    textPrimary = Color(0xFFF2F2F2),
    textSecondary = Color(0x99FFFFFF),
    textTertiary = Color(0x8AFFFFFF),
    textFaint = Color(0x4DFFFFFF),
    border = Color(0x14FFFFFF),
    line = Color(0x17FFFFFF),
    lineStrong = Color(0x29FFFFFF),
    soft = Color(0x08FFFFFF),
    hover = Color(0x0DFFFFFF),
    active = Color(0x14FFFFFF),
    field = Color(0x0FFFFFFF),
    highlight = Color(0xFFE8E8E8),
    onHighlight = Color(0xFF141414),
    accent = Color(0xFF05CFA4),
    onAccent = Color(0xFF0B1F1A),
    accentSoft = Color(0x2E05CFA4),
    accentText = Color(0xFF3DD9A4),
    success = Color(0xFF05CFA4),
    successSoft = Color(0x2E05CFA4),
    successText = Color(0xFF3DD9A4),
    warning = Color(0xFFF59E0B),
    warningSoft = Color(0x2EF59E0B),
    warningText = Color(0xFFFBBF24),
    help = Color(0xFFA855F7),
    helpSoft = Color(0x2EA855F7),
    helpText = Color(0xFFC084FC),
    danger = Color(0xFFFF7875),
    dangerSoft = Color(0x1FFF7875),
    dangerText = Color(0xFFFF7875),
    onDanger = Color(0xFFFFFFFF),
    focusRing = Color(0x26FFFFFF),
    codeBg = Color(0xFF282828),
    navActive = Color(0xFFE8E8E8),
    onNavActive = Color(0xFF141414)
)

val LocalAppColors = staticCompositionLocalOf { LightPalette }

private val AppTypography = Typography(
    displaySmall = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
)

/**
 * 应用主题
 * @param darkTheme 是否使用深色主题，由外部的主题模式决定
 * @param content 页面内容
 */
@Composable
fun PhoneStatusTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkPalette else LightPalette
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            secondary = colors.highlight,
            onSecondary = colors.onHighlight,
            tertiary = colors.help,
            background = colors.canvas,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.soft,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.lineStrong,
            error = colors.danger,
            onError = colors.onDanger
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            secondary = colors.highlight,
            onSecondary = colors.onHighlight,
            tertiary = colors.help,
            background = colors.canvas,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.soft,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.lineStrong,
            error = colors.danger,
            onError = colors.onDanger
        )
    }
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
    }
}
