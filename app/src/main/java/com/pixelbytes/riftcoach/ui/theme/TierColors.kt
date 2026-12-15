package com.pixelbytes.riftcoach.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** Fixed tier badge colours (S+ hot → C cool), the same in every theme so tiers read at a glance. Text on them is [OnAccent]. */
@Composable
fun tierColor(tier: String): Color = when (tier) {
    "S+" -> Color(0xFFF87171)
    "S" -> Color(0xFFFB923C)
    "A" -> Color(0xFFFACC15)
    "B" -> Color(0xFF4ADE80)
    "C" -> Color(0xFF60A5FA)
    else -> MaterialTheme.colorScheme.outline
}

/** Tier-list "moved up" arrow; the light-theme shade keeps 4.5:1 contrast on white. */
@Composable
fun trendUp(): Color = if (onDarkSurface()) Color(0xFF4ADE80) else Color(0xFF15803D)

/** Tier-list "moved down" arrow; the light-theme shade keeps 4.5:1 contrast on white. */
@Composable
fun trendDown(): Color = if (onDarkSurface()) Color(0xFFF87171) else Color(0xFFB91C1C)

/** Colours for the Material You swatch, which has no single accent to show. */
val WallpaperSwatch = listOf(
    Color(0xFFF87171), Color(0xFFFBBF24), Color(0xFF34D399), Color(0xFF60A5FA), Color(0xFFA78BFA), Color(0xFFF87171),
)

@Composable
private fun onDarkSurface() = MaterialTheme.colorScheme.surface.luminance() < DARK_LUMINANCE

private const val DARK_LUMINANCE = 0.5f
