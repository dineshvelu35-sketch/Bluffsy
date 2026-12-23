package com.bluffsy.game.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.bluffsy.game.R

/** Ice Blue + Half White by day, Midnight Navy by night. Sampled from the supplied mockup and logo. */
@Immutable
data class Palette(
    val dark: Boolean,
    val bg: Color,
    val ice: Color,
    val card: Color,
    val ink: Color,
    val mute: Color,
    val line: Color,
    val pri: Color,
    val onPri: Color,
    val acc: Color,
    val ok: Color,
    val tag: Color = Color(0xFFFFE7A8),
    val onTag: Color = Color(0xFF5A3D00),
    val paper: Color = Color(0xFFFFFCF2),
    val flap: Color = Color(0xFFFFF8E3),
    val paperInk: Color = Color(0xFF1B2A44),
    val rule: Color = Color(0xFFC9DCEB),
    val wa: Color = Color(0xFF1E8E4E),
)

val IceBlue = Palette(
    dark = false,
    bg = Color(0xFFF6F8FA), ice = Color(0xFFD6EBF8), card = Color(0xFFFFFFFF), ink = Color(0xFF0F2240),
    mute = Color(0xFF4F6178), line = Color(0xFFDCE5EE), pri = Color(0xFF0F2240), onPri = Color(0xFFFFFFFF),
    acc = Color(0xFFD9412F), ok = Color(0xFF1F7A55),
)

val MidnightNavy = Palette(
    dark = true,
    bg = Color(0xFF0E1A2B), ice = Color(0xFF16283E), card = Color(0xFF14243A), ink = Color(0xFFEAF3FB),
    mute = Color(0xFFA3B6CA), line = Color(0xFF253A52), pri = Color(0xFFBFE0F7), onPri = Color(0xFF0E1A2B),
    acc = Color(0xFFFF8070), ok = Color(0xFF6FD3A6),
)

val LocalPalette = staticCompositionLocalOf { IceBlue }

@Composable
fun pal(): Palette = LocalPalette.current

val Display = FontFamily(
    Font(R.font.baloo2_bold, FontWeight.Bold),
    Font(R.font.baloo2_extrabold, FontWeight.ExtraBold),
)
val Body = FontFamily(
    Font(R.font.atkinson_regular, FontWeight.Normal),
    Font(R.font.atkinson_bold, FontWeight.Bold),
)

private fun typography() = Typography(
    displayLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.ExtraBold, fontSize = 64.sp, lineHeight = 64.sp),
    displayMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.ExtraBold, fontSize = 42.sp, lineHeight = 44.sp),
    displaySmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 23.sp),
    bodyLarge = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 18.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 22.sp),
    labelMedium = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp),
)

/** [scale] is the in-app text size (Normal, Large, Extra large), on top of the phone's own font size. */
@Composable
fun BluffsyTheme(p: Palette, scale: Float, content: @Composable () -> Unit) {
    val scheme = if (p.dark) darkColorScheme(
        primary = p.pri, onPrimary = p.onPri, background = p.bg, onBackground = p.ink, surface = p.card, onSurface = p.ink,
        surfaceVariant = p.ice, onSurfaceVariant = p.mute, outline = p.line,
        surfaceContainerLowest = p.bg, surfaceContainerLow = p.card, surfaceContainer = p.card,
        surfaceContainerHigh = p.card, surfaceContainerHighest = p.ice, surfaceTint = p.card,
    ) else lightColorScheme(
        primary = p.pri, onPrimary = p.onPri, background = p.bg, onBackground = p.ink, surface = p.card, onSurface = p.ink,
        surfaceVariant = p.ice, onSurfaceVariant = p.mute, outline = p.line,
        surfaceContainerLowest = p.bg, surfaceContainerLow = p.card, surfaceContainer = p.card,
        surfaceContainerHigh = p.card, surfaceContainerHighest = p.ice, surfaceTint = p.card,
    )
    val d = LocalDensity.current
    CompositionLocalProvider(LocalPalette provides p, LocalDensity provides Density(d.density, d.fontScale * scale)) {
        MaterialTheme(colorScheme = scheme, typography = typography(), content = content)
    }
}
