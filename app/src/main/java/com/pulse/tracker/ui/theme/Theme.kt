package com.pulse.tracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pulse.tracker.domain.model.AppStyle

/** Everything a screen needs to paint itself in the currently selected style. */
@Immutable
data class MotionPalette(
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val glass: Color,
    val glassBorder: Color,
    val accent: Color,
    val accentAlt: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textMuted: Color
) {
    val accentBrush: Brush get() = Brush.linearGradient(listOf(accent, accentAlt))
}

object MotionPalettes {

    /** Default: deep burgundy with glowing orange -> pink accents. */
    val BurgundyGlow = MotionPalette(
        backgroundTop = Color(0xFF3B0D24),
        backgroundBottom = Color(0xFF12050C),
        glass = Color.White.copy(alpha = 0.08f),
        glassBorder = Color.White.copy(alpha = 0.18f),
        accent = Color(0xFFFF8A3D),
        accentAlt = Color(0xFFFF3D81),
        onAccent = Color.White,
        textPrimary = Color(0xFFFFF4F0),
        textMuted = Color(0xFFC9A6B4)
    )

    val MidnightNeon = MotionPalette(
        backgroundTop = Color(0xFF10131A),
        backgroundBottom = Color(0xFF05060A),
        glass = Color.White.copy(alpha = 0.07f),
        glassBorder = Color.White.copy(alpha = 0.14f),
        accent = Color(0xFF39FF14),
        accentAlt = Color(0xFFFF6B1A),
        onAccent = Color.Black,
        textPrimary = Color(0xFFF2F4F8),
        textMuted = Color(0xFF8A93A3)
    )

    val OceanGlass = MotionPalette(
        backgroundTop = Color(0xFF0B2F45),
        backgroundBottom = Color(0xFF040E17),
        glass = Color.White.copy(alpha = 0.08f),
        glassBorder = Color.White.copy(alpha = 0.18f),
        accent = Color(0xFF2DE2E6),
        accentAlt = Color(0xFF8C6CFF),
        onAccent = Color(0xFF021018),
        textPrimary = Color(0xFFEAF8FB),
        textMuted = Color(0xFF8FB3C2)
    )

    val GraphiteGold = MotionPalette(
        backgroundTop = Color(0xFF2A2620),
        backgroundBottom = Color(0xFF0A0908),
        glass = Color.White.copy(alpha = 0.07f),
        glassBorder = Color.White.copy(alpha = 0.16f),
        accent = Color(0xFFFFC857),
        accentAlt = Color(0xFFFF8A5B),
        onAccent = Color(0xFF1A1206),
        textPrimary = Color(0xFFFFF8EC),
        textMuted = Color(0xFFB5A998)
    )

    fun forStyle(style: AppStyle): MotionPalette = when (style) {
        AppStyle.BURGUNDY_GLOW -> BurgundyGlow
        AppStyle.MIDNIGHT_NEON -> MidnightNeon
        AppStyle.OCEAN_GLASS -> OceanGlass
        AppStyle.GRAPHITE_GOLD -> GraphiteGold
    }
}

val LocalMotionPalette = staticCompositionLocalOf { MotionPalettes.BurgundyGlow }

/** Light-weight oversized numerals + tracked small caps give the "modern health app" look. */
val MotionTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light,
        fontSize = 72.sp, lineHeight = 76.sp, letterSpacing = (-2).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light,
        fontSize = 48.sp, lineHeight = 52.sp, letterSpacing = (-1).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp, lineHeight = 34.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp, lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium,
        fontSize = 16.sp, lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium,
        fontSize = 12.sp, letterSpacing = 1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp, letterSpacing = 1.5.sp
    )
)

/** Wrap the app in this; switching [style] re-themes every screen instantly. */
@Composable
fun MotionTheme(style: AppStyle, content: @Composable () -> Unit) {
    val palette = MotionPalettes.forStyle(style)
    val scheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        secondary = palette.accentAlt,
        onSecondary = palette.onAccent,
        background = palette.backgroundBottom,
        onBackground = palette.textPrimary,
        surface = palette.backgroundTop,
        onSurface = palette.textPrimary,
        onSurfaceVariant = palette.textMuted
    )
    CompositionLocalProvider(LocalMotionPalette provides palette) {
        MaterialTheme(colorScheme = scheme, typography = MotionTypography, content = content)
    }
}
