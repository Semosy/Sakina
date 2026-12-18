package com.sakina.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sakina.app.data.AppSettings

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

val LocalPalette = staticCompositionLocalOf { PALETTES[0] }
val LocalSettings = compositionLocalOf { AppSettings() }

private val SakinaType = Typography().copy(
    bodyLarge = TextStyle(fontSize = 18.sp, lineHeight = 28.sp),
    bodyMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    titleLarge = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
)

@Composable
fun SakinaTheme(index: Int, content: @Composable () -> Unit) {
    val p = PALETTES[index.coerceIn(0, PALETTES.lastIndex)]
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
