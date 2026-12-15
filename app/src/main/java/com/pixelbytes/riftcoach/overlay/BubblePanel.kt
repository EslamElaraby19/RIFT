package com.pixelbytes.riftcoach.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixelbytes.riftcoach.R
import com.pixelbytes.riftcoach.data.model.Champion
import com.pixelbytes.riftcoach.data.model.TierEntry
import com.pixelbytes.riftcoach.data.settings.ThemeMode
import com.pixelbytes.riftcoach.ui.coach.CounterPanel
import com.pixelbytes.riftcoach.ui.coach.CounterState
import com.pixelbytes.riftcoach.ui.theme.RiftTheme
import com.pixelbytes.riftcoach.ui.theme.ThemeState
import com.pixelbytes.riftcoach.ui.theme.Wordmark
import com.pixelbytes.riftcoach.ui.tiers.TierList

/**
 * The bubble's panel: draggable header, Counters / Tier list tabs. Always dark (it sits over the game)
 * and drawn at [PANEL_SCALE] so more fits in the same window.
 */
@Composable
internal fun BubblePanel(
    counter: CounterState,
    champions: List<Champion>,
    tiers: List<TierEntry>,
    palette: Int,
    amoled: Boolean,
    onScan: () -> Unit,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onClose: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    Scaled(PANEL_SCALE) {
        RiftTheme(ThemeState(ThemeMode.Dark, palette, amoled)) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
                Column(Modifier.fillMaxSize().padding(start = 14.dp, end = 6.dp, bottom = 8.dp)) {
                    Header(onDrag, onClose)
                    Box(Modifier.weight(1f).padding(end = 8.dp)) {
                        if (tab == 0) {
                            Column(Modifier.verticalScroll(rememberScrollState())) {
                                CounterPanel(counter, champions, compact = true, onScan = onScan, onOpen = null)
                            }
                        } else {
                            // Extra small so the whole tier list fits at a glance.
                            Scaled(TIERS_SCALE) { TierList(tiers, champions, compact = true, onOpen = null) }
                        }
                    }
                    Tabs(tab) { tab = it }
                }
            }
        }
    }
}

@Composable
private fun Header(onDrag: (Float, Float) -> Unit, onClose: () -> Unit) = Row(
    Modifier.pointerInput(Unit) {
        detectDragGestures { change, drag ->
            change.consume()
            onDrag(drag.x, drag.y)
        }
    },
    verticalAlignment = Alignment.CenterVertically,
) {
    Icon(painterResource(R.drawable.ic_rift), null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.width(8.dp))
    Text(stringResource(R.string.app_name), style = Wordmark.merge(TextStyle(fontSize = 13.sp, letterSpacing = 4.sp)))
    Icon(
        Icons.Outlined.DragIndicator,
        stringResource(R.string.drag_to_move),
        Modifier.padding(start = 8.dp).size(18.dp).weight(1f),
        tint = MaterialTheme.colorScheme.outline,
    )
    IconButton(onClose) { Icon(Icons.Outlined.Close, stringResource(R.string.close_panel)) }
}

@Composable
private fun Tabs(selected: Int, onSelect: (Int) -> Unit) {
    val tabs = listOf(R.string.tab_counters to Icons.Outlined.Bolt, R.string.tier_list to Icons.Outlined.Leaderboard)
    Row(Modifier.padding(top = 6.dp, end = 8.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        tabs.forEachIndexed { i, (label, icon) ->
            val on = selected == i
            val fg = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            Row(
                Modifier.weight(1f).clip(CircleShape)
                    .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { onSelect(i) }
                    .heightIn(min = 44.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, Modifier.size(18.dp), tint = fg)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(label), color = fg, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Draws [content] at [scale] of normal size by shrinking density (dp and sp alike). */
@Composable
private fun Scaled(scale: Float, content: @Composable () -> Unit) {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density * scale, d.fontScale), content = content)
}

private const val PANEL_SCALE = 0.78f
private const val TIERS_SCALE = 0.8f
