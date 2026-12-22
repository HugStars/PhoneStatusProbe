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
 * 应用自定义配色
 */
@Immutable
data class AppColors(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val surface: Color,
    val surfaceStrong: Color,
    val surfaceHover: Color,
    val border: Color,
    val borderSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSecondary: Color,
    val accentTertiary: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val onAccent: Color
)

private val DarkPalette = AppColors(
    isDark = true,
    bgTop = Color(0xFF070B16),
    bgMid = Color(0xFF0B1222),
    bgBottom = Color(0xFF06101E),
    surface = Color(0xB3131B2C),
    surfaceStrong = Color(0xE0192338),
    surfaceHover = Color(0xFF1F2B44),
    border = Color(0x33FFFFFF),
    borderSoft = Color(0x1AFFFFFF),
    textPrimary = Color(0xFFF4F8FF),
    textSecondary = Color(0xFFA5B4CC),
    textTertiary = Color(0xFF6F819C),
    accent = Color(0xFF5BE1FF),
    accentSecondary = Color(0xFF7C8CFF),
    accentTertiary = Color(0xFFB58CFF),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFFB7185),
    onAccent = Color(0xFF06101E)
)

private val LightPalette = AppColors(
    isDark = false,
    bgTop = Color(0xFFF7FAFF),
    bgMid = Color(0xFFEDF3FF),
    bgBottom = Color(0xFFE5ECFA),
    surface = Color(0xBFFFFFFF),
    surfaceStrong = Color(0xF2FFFFFF),
    surfaceHover = Color(0xFFF0F5FF),
    border = Color(0x33233A66),
    borderSoft = Color(0x1F233A66),
    textPrimary = Color(0xFF0D1B33),
    textSecondary = Color(0xFF52627A),
    textTertiary = Color(0xFF8A98AD),
    accent = Color(0xFF0EA5E9),
    accentSecondary = Color(0xFF4F6EF7),
    accentTertiary = Color(0xFF8B5CF6),
    success = Color(0xFF16A34A),
    warning = Color(0xFFD97706),
    danger = Color(0xFFE11D48),
    onAccent = Color(0xFFFFFFFF)
)

val LocalAppColors = staticCompositionLocalOf { DarkPalette }

private val AppTypography = Typography(
    displaySmall = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 17.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
)

/**
 * 应用主题
 * @param darkTheme 是否使用深色主题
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
            secondary = colors.accentSecondary,
            tertiary = colors.accentTertiary,
            background = colors.bgTop,
            surface = colors.surfaceStrong,
            onPrimary = colors.onAccent,
            onBackground = colors.textPrimary,
            onSurface = colors.textPrimary
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            secondary = colors.accentSecondary,
            tertiary = colors.accentTertiary,
            background = colors.bgTop,
            surface = colors.surfaceStrong,
            onPrimary = colors.onAccent,
            onBackground = colors.textPrimary,
            onSurface = colors.textPrimary
        )
    }
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
    }
}
