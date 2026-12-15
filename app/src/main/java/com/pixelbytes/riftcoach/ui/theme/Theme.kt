package com.pixelbytes.riftcoach.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.pixelbytes.riftcoach.data.settings.ThemeMode

/** What the user picked in Settings > Appearance. */
data class ThemeState(val mode: ThemeMode, val palette: Int, val amoled: Boolean)

@Composable
fun isDark(t: ThemeState) = when (t.mode) {
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
    ThemeMode.System -> isSystemInDarkTheme()
}

@Composable
fun RiftTheme(t: ThemeState, content: @Composable () -> Unit) {
    val colors = scheme(t)
    MaterialTheme(colorScheme = colors, typography = RiftTypography) {
        // Bare Text() outside a Surface still gets readable on-background text and the theme's body face.
        CompositionLocalProvider(
            LocalContentColor provides colors.onBackground,
            LocalTextStyle provides MaterialTheme.typography.bodyLarge,
            content = content,
        )
    }
}

/** Text on top of any tier or accent fill; these fills are always light enough for dark text. */
val OnAccent = Color(0xFF14110A)

/** The bubble's View colours (accent, background) in ARGB. The overlay is always dark, it sits over the game. */
fun overlayColors(context: Context, palette: Int, amoled: Boolean): Pair<Int, Int> {
    val accent = if (palette == WALLPAPER) {
        context.getColor(android.R.color.system_accent1_200)
    } else {
        Palettes[palette.coerceIn(Palettes.indices)].dark.toArgb()
    }
    val background = if (amoled) 0xF2000000.toInt() else 0xF20B0F15.toInt()
    return accent to background
}

@Composable
private fun scheme(t: ThemeState): ColorScheme {
    val dark = isDark(t)
    if (t.palette == WALLPAPER) {
        val ctx = LocalContext.current
        val s = if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        return if (dark && t.amoled) s.amoled() else s
    }
    val p = Palettes[t.palette.coerceIn(Palettes.indices)]
    return if (dark) darkScheme(p.dark).let { if (t.amoled) it.amoled() else it } else lightScheme(p.light)
}

private fun darkScheme(accent: Color) = darkColorScheme(
    primary = accent, onPrimary = OnAccent,
    primaryContainer = accent.copy(alpha = 0.18f).compositeOver(Color(0xFF12161D)), onPrimaryContainer = accent,
    secondary = accent, tertiary = accent,
    // Selected segments, chips and the nav pill use secondaryContainer.
    secondaryContainer = accent.copy(alpha = 0.22f).compositeOver(Color(0xFF0B0F15)), onSecondaryContainer = accent,
    background = Color(0xFF0B0F15), onBackground = Color(0xFFE8EAED),
    surface = Color(0xFF0B0F15), onSurface = Color(0xFFE8EAED),
    surfaceVariant = Color(0xFF1C222B), onSurfaceVariant = Color(0xFFA9B1BC),
    surfaceContainerLowest = Color(0xFF070A0E), surfaceContainerLow = Color(0xFF10151C),
    surfaceContainer = Color(0xFF141A22), surfaceContainerHigh = Color(0xFF1A2029), surfaceContainerHighest = Color(0xFF212833),
    outline = Color(0xFF4A5361), outlineVariant = Color(0xFF262D38),
)

private fun lightScheme(accent: Color) = lightColorScheme(
    primary = accent, onPrimary = Color.White,
    primaryContainer = accent.copy(alpha = 0.12f).compositeOver(Color.White), onPrimaryContainer = accent,
    secondary = accent, tertiary = accent,
    secondaryContainer = accent.copy(alpha = 0.14f).compositeOver(Color.White), onSecondaryContainer = accent,
    background = Color(0xFFF6F7F9), onBackground = Color(0xFF14171C),
    surface = Color(0xFFF6F7F9), onSurface = Color(0xFF14171C),
    surfaceVariant = Color(0xFFE6E9EE), onSurfaceVariant = Color(0xFF4F5866),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFBFBFC),
    surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFEEF0F3), surfaceContainerHighest = Color(0xFFE6E9EE),
    outline = Color(0xFF8A93A0), outlineVariant = Color(0xFFDDE1E7),
)

/** Pure black backgrounds; cards keep a faint lift so they stay visible. */
private fun ColorScheme.amoled() = copy(
    background = Color.Black, surface = Color.Black, surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF080808), surfaceContainer = Color(0xFF0E0E0E),
    surfaceContainerHigh = Color(0xFF151515), surfaceContainerHighest = Color(0xFF1C1C1C),
    outlineVariant = Color(0xFF222222),
)
