package com.pixelbytes.riftcoach.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** One destination of [FloatingNav]. */
data class NavItem<T>(val key: T, val label: String, val icon: ImageVector)

/** Minimal floating pill: icons only, the selected destination grows to show its label. */
@Composable
fun <T> FloatingNav(items: List<NavItem<T>>, selected: T, onSelect: (T) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 4.dp, bottom = 12.dp, start = 12.dp, end = 12.dp), contentAlignment = Alignment.Center) {
        Surface(
            shape = CircleShape,
            color = cs.surfaceContainerHigh,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.8f)),
        ) {
            Row(Modifier.padding(5.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                items.forEach { item ->
                    val on = item.key == selected
                    val bg by animateColorAsState(if (on) cs.primary else Color.Transparent, tween(NAV_MS), label = "navBg")
                    val fg by animateColorAsState(if (on) cs.onPrimary else cs.onSurfaceVariant, tween(NAV_MS), label = "navFg")
                    Row(
                        Modifier.clip(CircleShape).background(bg)
                            .clickable(role = Role.Tab) { onSelect(item.key) }
                            .semantics { this.selected = on }
                            .heightIn(min = 46.dp).padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(item.icon, item.label, Modifier.size(21.dp), tint = fg)
                        AnimatedVisibility(
                            on,
                            enter = fadeIn(tween(NAV_MS)) + expandHorizontally(tween(NAV_MS)),
                            exit = fadeOut(tween(110)) + shrinkHorizontally(tween(140)),
                        ) {
                            Text(
                                item.label,
                                Modifier.padding(start = 6.dp),
                                color = fg,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val NAV_MS = 200
