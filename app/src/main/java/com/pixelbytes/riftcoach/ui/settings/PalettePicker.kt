package com.pixelbytes.riftcoach.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixelbytes.riftcoach.R
import com.pixelbytes.riftcoach.ui.theme.OnAccent
import com.pixelbytes.riftcoach.ui.theme.Palettes
import com.pixelbytes.riftcoach.ui.theme.ThemeState
import com.pixelbytes.riftcoach.ui.theme.WALLPAPER
import com.pixelbytes.riftcoach.ui.theme.WallpaperSwatch
import com.pixelbytes.riftcoach.ui.theme.isDark

/** One swatch per accent plus a rainbow "Auto" swatch for wallpaper colours. */
@Composable
internal fun PalettePicker(theme: ThemeState, onTheme: (ThemeState) -> Unit) {
    val dark = isDark(theme)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Palettes.forEachIndexed { i, p ->
            Swatch(if (dark) p.dark else p.light, stringResource(p.name), theme.palette == i) { onTheme(theme.copy(palette = i)) }
        }
        Swatch(null, stringResource(R.string.palette_auto), theme.palette == WALLPAPER) { onTheme(theme.copy(palette = WALLPAPER)) }
    }
}

@Composable
private fun Swatch(color: Color?, name: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val description = stringResource(R.string.x_theme, name)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(40.dp)) {
        Box(
            Modifier.size(40.dp).clip(CircleShape)
                .border(2.dp, if (selected) cs.onSurface else Color.Transparent, CircleShape)
                .padding(4.dp).clip(CircleShape)
                .background(color?.let { Brush.linearGradient(listOf(it, it)) } ?: Brush.sweepGradient(WallpaperSwatch))
                .clickable(role = Role.RadioButton, onClick = onClick)
                .semantics {
                    contentDescription = description
                    this.selected = selected
                },
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Icon(Icons.Outlined.Check, null, Modifier.size(16.dp), tint = if (color != null && color.luminance() > SWATCH_LIGHT) OnAccent else Color.White)
        }
        Text(
            name,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
            color = cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}


/** Above this luminance a swatch is light enough for dark check marks. */
private const val SWATCH_LIGHT = 0.4f
