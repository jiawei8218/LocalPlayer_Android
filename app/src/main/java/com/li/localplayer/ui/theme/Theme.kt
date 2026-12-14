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
 * 2.8 视觉规范：shadcn 式中性底色、发丝边框与轻透明表面。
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
    paper = Color(0xFFFAFAFA),
    raised = Color(0xFFFFFFFF),
    tile = Color(0xFFF4F4F5),
    control = Color(0xFFFFFFFF),
    ink = Color(0xFF18181B),
    muted = Color(0xFF71717A),
    accent = Color(0xFF2563EB),
    onAccent = Color(0xFFFFFFFF),
    accentText = Color(0xFF2563EB),
    accentDeep = Color(0xFF18181B),
    accentSoft = Color(0xFFEFF6FF),
    hairline = Color(0xFFE4E4E7),
    gold = Color(0xFF6366F1),
    coverStart = Color(0xFF2563EB),
    coverEnd = Color(0xFF4F46E5)
)

private val DarkPalette = AppPalette(
    paper = Color(0xFF09090B),
    raised = Color(0xFF18181B),
    tile = Color(0xFF27272A),
    control = Color(0xFF3F3F46),
    ink = Color(0xFFFAFAFA),
    muted = Color(0xFFA1A1AA),
    accent = Color(0xFF3B82F6),
    onAccent = Color(0xFFFFFFFF),
    accentText = Color(0xFF60A5FA),
    accentDeep = Color(0xFFFAFAFA),
    accentSoft = Color(0xFF172554),
    hairline = Color(0xFF2E2E33),
    gold = Color(0xFF818CF8),
    coverStart = Color(0xFF3B82F6),
    coverEnd = Color(0xFF6366F1)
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
    secondaryContainer = Color(0xFFF4F4F5),
    onSecondaryContainer = Color(0xFF18181B),
    background = LightPalette.paper,
    onBackground = LightPalette.ink,
    surface = LightPalette.raised,
    onSurface = LightPalette.ink,
    surfaceVariant = LightPalette.tile,
    onSurfaceVariant = LightPalette.muted,
    outline = LightPalette.hairline,
    outlineVariant = Color(0xFFF0F0F2),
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
    secondaryContainer = Color(0xFF27272A),
    onSecondaryContainer = Color(0xFFFAFAFA),
    background = DarkPalette.paper,
    onBackground = DarkPalette.ink,
    surface = DarkPalette.raised,
    onSurface = DarkPalette.ink,
    surfaceVariant = DarkPalette.tile,
    onSurfaceVariant = DarkPalette.muted,
    outline = DarkPalette.hairline,
    outlineVariant = Color(0xFF232327),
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
