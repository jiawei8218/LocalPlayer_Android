package com.li.localplayer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * 2.0 视觉规范：iOS 式克制扁平、系统蓝、清晰分组与足够留白。
 * 所有界面颜色都从这里取，切换主题时整页一起变化。
 */
@Immutable
data class AppPalette(
    val paper: Color,
    val raised: Color,
    val tile: Color,
    val control: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val accentText: Color,
    val accentDeep: Color,
    val accentSoft: Color,
    val hairline: Color,
    val gold: Color,
    val coverStart: Color,
    val coverEnd: Color
)

private val LightPalette = AppPalette(
    paper = Color(0xFFF5F5F7),
    raised = Color(0xFFFFFFFF),
    tile = Color(0xFFE9E9EE),
    control = Color(0xFFFFFFFF),
    ink = Color(0xFF1D1D1F),
    muted = Color(0xFF86868B),
    accent = Color(0xFF007AFF),
    onAccent = Color(0xFFFFFFFF),
    accentText = Color(0xFF007AFF),
    accentDeep = Color(0xFF1D1D1F),
    accentSoft = Color(0xFFE8F1FF),
    hairline = Color(0xFFDCDCE1),
    gold = Color(0xFF5E5CE6),
    coverStart = Color(0xFF0A84FF),
    coverEnd = Color(0xFF5E5CE6)
)

private val DarkPalette = AppPalette(
    paper = Color(0xFF000000),
    raised = Color(0xFF1C1C1E),
    tile = Color(0xFF2C2C2E),
    control = Color(0xFF3A3A3C),
    ink = Color(0xFFF5F5F7),
    muted = Color(0xFF98989F),
    accent = Color(0xFF0A84FF),
    onAccent = Color(0xFFFFFFFF),
    accentText = Color(0xFF64A9FF),
    accentDeep = Color(0xFFF5F5F7),
    accentSoft = Color(0xFF17253A),
    hairline = Color(0xFF38383A),
    gold = Color(0xFF8B8AF9),
    coverStart = Color(0xFF0A84FF),
    coverEnd = Color(0xFF5E5CE6)
)

private val LocalAppPalette = staticCompositionLocalOf { LightPalette }

object AppTheme {
    val colors: AppPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalAppPalette.current
}

private val LightColors = lightColorScheme(
    primary = LightPalette.accent,
    onPrimary = LightPalette.onAccent,
    primaryContainer = LightPalette.accentSoft,
    onPrimaryContainer = LightPalette.accentDeep,
    secondary = LightPalette.gold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8E8ED),
    onSecondaryContainer = Color(0xFF1D1D1F),
    background = LightPalette.paper,
    onBackground = LightPalette.ink,
    surface = LightPalette.raised,
    onSurface = LightPalette.ink,
    surfaceVariant = LightPalette.tile,
    onSurfaceVariant = LightPalette.muted,
    outline = LightPalette.hairline,
    outlineVariant = Color(0xFFECECF0),
    error = Color(0xFFFF3B30),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = DarkPalette.accentText,
    onPrimary = DarkPalette.onAccent,
    primaryContainer = DarkPalette.accentSoft,
    onPrimaryContainer = DarkPalette.accentDeep,
    secondary = DarkPalette.gold,
    onSecondary = Color(0xFF201607),
    secondaryContainer = Color(0xFF2C2C2E),
    onSecondaryContainer = Color(0xFFF5F5F7),
    background = DarkPalette.paper,
    onBackground = DarkPalette.ink,
    surface = DarkPalette.raised,
    onSurface = DarkPalette.ink,
    surfaceVariant = DarkPalette.tile,
    onSurfaceVariant = DarkPalette.muted,
    outline = DarkPalette.hairline,
    outlineVariant = Color(0xFF22262D),
    error = Color(0xFFFF453A),
    onError = Color.White
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        letterSpacing = 0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        letterSpacing = 0.1.sp
    )
)

@Composable
fun LocalPlayerTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = AppTypography,
            content = content
        )
    }
}
