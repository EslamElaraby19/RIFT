package com.pixelbytes.riftcoach.ui.coach

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pixelbytes.riftcoach.R
import com.pixelbytes.riftcoach.ui.components.SourceNote
import com.pixelbytes.riftcoach.ui.main.MainViewModel

/** Bubble switch on top, then the enemy picker and counter picks. */
@Composable
fun CoachScreen(vm: MainViewModel, onToggleBubble: () -> Unit, onScan: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BubbleCard(vm.bubbleOn, onToggleBubble)
        val error = vm.syncError
        if (vm.data.champions.isEmpty() && error != null) {
            Text(stringResource(R.string.sync_failed_wrf, error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        CounterPanel(vm.counter, vm.data.champions, compact = false, onScan = onScan, onOpen = vm::openChampion)
        SourceNote()
    }
}

@Composable
private fun BubbleCard(on: Boolean, onToggle: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val dot by animateColorAsState(if (on) cs.primary else cs.outline, tween(220), label = "bubbleDot")
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainer,
        contentColor = cs.onSurface,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box {
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(0f to cs.primary.copy(alpha = 0.16f), 0.7f to Color.Transparent),
                ),
            )
            Icon(
                painterResource(R.drawable.ic_rift), null,
                Modifier.align(Alignment.CenterEnd).padding(end = 4.dp).size(136.dp),
                tint = cs.primary.copy(alpha = 0.08f),
            )
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(shape = CircleShape, color = cs.primary.copy(alpha = 0.14f)) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(if (on) R.string.bubble_on else R.string.bubble_off),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.primary,
                        )
                    }
                }
                Text(
                    stringResource(if (on) R.string.bubble_on_title else R.string.bubble_off_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = cs.onSurface,
                    modifier = Modifier.fillMaxWidth(0.86f),
                )
                Button(
                    onToggle,
                    Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                ) {
                    Icon(if (on) Icons.Outlined.Stop else Icons.Outlined.PlayArrow, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (on) R.string.stop_bubble else R.string.start_bubble), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
