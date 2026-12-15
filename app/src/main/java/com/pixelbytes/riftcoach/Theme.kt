package com.pixelbytes.riftcoach

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Accent per palette: [dark-mode accent, light-mode accent]. Last entry = wallpaper (Material You). */
data class Palette(val name: String, val dark: Color, val light: Color)

val Palettes = listOf(
    Palette("Hextech", Color(0xFFC8AA6E), Color(0xFF7A5C1F)),
    Palette("Rift", Color(0xFF2DD4BF), Color(0xFF0F766E)),
    Palette("Void", Color(0xFFA78BFA), Color(0xFF6D28D9)),
    Palette("Blood", Color(0xFFF87171), Color(0xFFB91C1C)),
    Palette("Jade", Color(0xFF4ADE80), Color(0xFF15803D)),
    Palette("Frost", Color(0xFF7DD3FC), Color(0xFF0369A1)),
)
const val WALLPAPER = 6

data class ThemeState(val mode: Int, val palette: Int, val amoled: Boolean)

@Composable
fun isDark(t: ThemeState) = when (t.mode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }

@Composable
fun scheme(t: ThemeState): ColorScheme {
    val dark = isDark(t)
    val ctx = LocalContext.current
    if (t.palette == WALLPAPER) {
        val s = if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        return if (dark && t.amoled) s.amoled() else s
    }
    val p = Palettes[t.palette.coerceIn(Palettes.indices)]
    return if (dark) {
        val s = darkColorScheme(
            primary = p.dark, onPrimary = Color(0xFF14110A),
            primaryContainer = p.dark.copy(alpha = 0.18f).compositeOver(Color(0xFF12161D)), onPrimaryContainer = p.dark,
            secondary = p.dark, tertiary = p.dark,
            // Selected segments and the nav pill use secondaryContainer.
            secondaryContainer = p.dark.copy(alpha = 0.22f).compositeOver(Color(0xFF0B0F15)), onSecondaryContainer = p.dark,
            background = Color(0xFF0B0F15), onBackground = Color(0xFFE8EAED),
            surface = Color(0xFF0B0F15), onSurface = Color(0xFFE8EAED),
            surfaceVariant = Color(0xFF1C222B), onSurfaceVariant = Color(0xFFA9B1BC),
            surfaceContainerLowest = Color(0xFF070A0E), surfaceContainerLow = Color(0xFF10151C),
            surfaceContainer = Color(0xFF141A22), surfaceContainerHigh = Color(0xFF1A2029), surfaceContainerHighest = Color(0xFF212833),
            outline = Color(0xFF4A5361), outlineVariant = Color(0xFF262D38),
        )
        if (t.amoled) s.amoled() else s
    } else lightColorScheme(
        primary = p.light, onPrimary = Color.White,
        primaryContainer = p.light.copy(alpha = 0.12f).compositeOver(Color.White), onPrimaryContainer = p.light,
        secondary = p.light, tertiary = p.light,
        secondaryContainer = p.light.copy(alpha = 0.14f).compositeOver(Color.White), onSecondaryContainer = p.light,
        background = Color(0xFFF6F7F9), onBackground = Color(0xFF14171C),
        surface = Color(0xFFF6F7F9), onSurface = Color(0xFF14171C),
        surfaceVariant = Color(0xFFE6E9EE), onSurfaceVariant = Color(0xFF4F5866),
        surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFBFBFC),
        surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFEEF0F3), surfaceContainerHighest = Color(0xFFE6E9EE),
        outline = Color(0xFF8A93A0), outlineVariant = Color(0xFFDDE1E7),
    )
}

/** Pure black backgrounds; cards keep a faint lift so they stay visible. */
private fun ColorScheme.amoled() = copy(
    background = Color.Black, surface = Color.Black, surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF080808), surfaceContainer = Color(0xFF0E0E0E),
    surfaceContainerHigh = Color(0xFF151515), surfaceContainerHighest = Color(0xFF1C1C1C),
    outlineVariant = Color(0xFF222222),
)

private fun Color.compositeOver(bg: Color) = Color(
    red = red * alpha + bg.red * (1 - alpha), green = green * alpha + bg.green * (1 - alpha),
    blue = blue * alpha + bg.blue * (1 - alpha), alpha = 1f,
)

/** Wordmark in a serif with wide tracking, a nod to the game's titling without copying its font. */
val Wordmark = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = 8.sp)

@Composable
fun RiftTheme(t: ThemeState, content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = scheme(t), typography = Typography(), content = content)

/** Overlay colours (plain Views) taken from the same palette, always dark since it sits over the game. */
fun overlayColors(ctx: android.content.Context, store: Store): Pair<Int, Int> {
    val accent = if (store.palette == WALLPAPER) ctx.getColor(android.R.color.system_accent1_200)
    else Palettes[store.palette.coerceIn(Palettes.indices)].dark.toArgb()
    val bg = if (store.amoled) 0xF2000000.toInt() else 0xF20B0F15.toInt()
    return accent to bg
}
