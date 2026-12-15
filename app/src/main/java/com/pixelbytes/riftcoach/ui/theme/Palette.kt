package com.pixelbytes.riftcoach.ui.theme

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.pixelbytes.riftcoach.R

/** An accent colour pair: [dark] for dark themes, [light] for light themes (darker, for contrast on white). */
data class Palette(@StringRes val name: Int, val dark: Color, val light: Color)

/** The built-in accents. Their order is stored in Settings.palette: only ever append. */
val Palettes = listOf(
    Palette(R.string.palette_hextech, Color(0xFFC8AA6E), Color(0xFF7A5C1F)),
    Palette(R.string.palette_rift, Color(0xFF2DD4BF), Color(0xFF0F766E)),
    Palette(R.string.palette_void, Color(0xFFA78BFA), Color(0xFF6D28D9)),
    Palette(R.string.palette_blood, Color(0xFFF87171), Color(0xFFB91C1C)),
    Palette(R.string.palette_jade, Color(0xFF4ADE80), Color(0xFF15803D)),
    Palette(R.string.palette_frost, Color(0xFF7DD3FC), Color(0xFF0369A1)),
)

/** Palette index meaning "Material You colours from the wallpaper". */
val WALLPAPER = Palettes.size
