package com.sakina.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sakina.app.data.AppSettings
import kotlin.math.abs

data class Palette(
    val bg: Color,
    val surface: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val outline: Color
)

val PALETTES = listOf(
    Palette(Color(0xFF0E1520), Color(0xFF162030), Color(0xFFD8DEE8), Color(0xFF93A0B3), Color(0xFF7FA3C7), Color(0xFF2A374A)),
    Palette(Color(0xFF0F1613), Color(0xFF18221D), Color(0xFFD9E0DA), Color(0xFF97A89B), Color(0xFF86A992), Color(0xFF2B3A31)),
    Palette(Color(0xFF17120E), Color(0xFF211A14), Color(0xFFE4DACD), Color(0xFFA89C8B), Color(0xFFC9A27A), Color(0xFF3A2E23))
)

/** Index of the person's own colour in the palette setting. */
const val CUSTOM_PALETTE = 3

/** While the colour finder is open, the whole app shows this palette live. */
object ThemePreview {
    var palette by mutableStateOf<Palette?>(null)
}

fun hslColor(h: Float, s: Float, l: Float): Color {
    val c = (1f - abs(2f * l - 1f)) * s
    val hp = (((h % 360f) + 360f) % 360f) / 60f
    val x = c * (1f - abs(hp % 2f - 1f))
    val rgb = when {
        hp < 1f -> Triple(c, x, 0f)
        hp < 2f -> Triple(x, c, 0f)
        hp < 3f -> Triple(0f, c, x)
        hp < 4f -> Triple(0f, x, c)
        hp < 5f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    val m = l - c / 2f
    return Color(
        (rgb.first + m).coerceIn(0f, 1f),
        (rgb.second + m).coerceIn(0f, 1f),
        (rgb.third + m).coerceIn(0f, 1f)
    )
}

/** Builds a calm dark palette around one chosen hue. [sat] is the accent saturation (0..1). */
fun customPalette(hue: Float, sat: Float): Palette {
    val s = sat.coerceIn(0.04f, 0.8f)
    val k = (s * 0.5f).coerceIn(0.03f, 0.25f)
    return Palette(
        bg = hslColor(hue, k, 0.075f),
        surface = hslColor(hue, k * 0.9f, 0.115f),
        text = hslColor(hue, k * 0.6f, 0.88f),
        muted = hslColor(hue, k * 0.6f + 0.02f, 0.62f),
        accent = hslColor(hue, s, 0.68f),
        outline = hslColor(hue, k * 0.8f, 0.2f)
    )
}

fun lerpPalette(a: Palette, b: Palette, t: Float): Palette = Palette(
    androidx.compose.ui.graphics.lerp(a.bg, b.bg, t),
    androidx.compose.ui.graphics.lerp(a.surface, b.surface, t),
    androidx.compose.ui.graphics.lerp(a.text, b.text, t),
    androidx.compose.ui.graphics.lerp(a.muted, b.muted, t),
    androidx.compose.ui.graphics.lerp(a.accent, b.accent, t),
    androidx.compose.ui.graphics.lerp(a.outline, b.outline, t)
)

fun resolvePalette(index: Int, customHue: Int, customSat: Int): Palette =
    if (index == CUSTOM_PALETTE && customHue >= 0) customPalette(customHue.toFloat(), customSat / 100f)
    else PALETTES[index.coerceIn(0, PALETTES.lastIndex)]

val LocalPalette = staticCompositionLocalOf { PALETTES[0] }
val LocalSettings = compositionLocalOf { AppSettings() }

private val SakinaType = Typography().copy(
    bodyLarge = TextStyle(fontSize = 18.sp, lineHeight = 28.sp),
    bodyMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    titleLarge = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
)

@Composable
fun SakinaTheme(index: Int, customHue: Int, customSat: Int, content: @Composable () -> Unit) {
    val p = ThemePreview.palette ?: resolvePalette(index, customHue, customSat)
    val scheme = darkColorScheme(
        primary = p.accent,
        onPrimary = p.bg,
        secondary = p.accent,
        background = p.bg,
        onBackground = p.text,
        surface = p.surface,
        onSurface = p.text,
        surfaceVariant = p.surface,
        onSurfaceVariant = p.muted,
        outline = p.outline
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, typography = SakinaType, content = content)
    }
}
