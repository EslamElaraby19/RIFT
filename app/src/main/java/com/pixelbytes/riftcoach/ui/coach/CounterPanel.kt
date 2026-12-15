package com.pixelbytes.riftcoach.ui.coach

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pixelbytes.riftcoach.R
import com.pixelbytes.riftcoach.data.model.Champion
import com.pixelbytes.riftcoach.domain.CounterPicker
import com.pixelbytes.riftcoach.domain.Suggestion
import com.pixelbytes.riftcoach.ui.components.GameIcon
import com.pixelbytes.riftcoach.ui.components.LanePicker
import com.pixelbytes.riftcoach.ui.components.SearchField
import com.pixelbytes.riftcoach.ui.components.laneName

/**
 * Enemy picker → best counter picks for the chosen lane. Used by the Coach tab and the bubble.
 * [compact] trims spacing for the overlay; [onScan] shows the scan button; [onOpen] makes picks tappable.
 */
@Composable
fun CounterPanel(
    state: CounterState,
    champions: List<Champion>,
    compact: Boolean,
    onScan: (() -> Unit)?,
    onOpen: ((Champion) -> Unit)?,
) {
    val cs = MaterialTheme.colorScheme
    val bySlug = remember(champions) { champions.associateBy { it.slug } }
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
        // Search first: in the bubble it must stay above the keyboard.
        Row(verticalAlignment = Alignment.CenterVertically) {
            SearchField(
                value = state.query,
                onChange = { state.query = it },
                placeholder = stringResource(if (state.isFull) R.string.enemy_team_full else R.string.add_enemy),
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.PersonAdd,
                enabled = !state.isFull,
            )
            if (onScan != null) {
                Spacer(Modifier.width(8.dp))
                FilledTonalIconButton(
                    onScan,
                    Modifier.size(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = cs.primaryContainer,
                        contentColor = cs.onPrimaryContainer,
                    ),
                ) {
                    Icon(Icons.Outlined.DocumentScanner, stringResource(R.string.scan_screenshot))
                }
            }
        }
        scanStatusText(state.scan, bySlug)?.let { ScanNote(it, failed = state.scan is ScanStatus.Failed) }
        Matches(state, champions)
        EnemyChips(state, bySlug)
        LanePicker(state.lane, state::selectLane, small = compact)
        Results(state, champions, bySlug, compact, onOpen)
    }
}

@Composable
private fun ScanNote(text: String, failed: Boolean) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (failed) cs.errorContainer.copy(alpha = 0.32f) else cs.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (failed) Icons.Outlined.ErrorOutline else Icons.Outlined.Info,
                null,
                Modifier.size(16.dp),
                tint = if (failed) cs.error else cs.primary,
            )
            Spacer(Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, color = if (failed) cs.error else cs.onSurfaceVariant)
        }
    }
}

@Composable
private fun Matches(state: CounterState, champions: List<Champion>) {
    val q = state.query.trim()
    val matches = remember(q, champions, state.enemies) {
        if (q.isEmpty()) emptyList()
        else champions.filter { it.slug !in state.enemies && it.name.contains(q, ignoreCase = true) }
            .sortedByDescending { it.name.startsWith(q, ignoreCase = true) }
            .take(MAX_MATCHES)
    }
    if (matches.isEmpty()) return
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(matches, key = { it.slug }) { c ->
            val shape = RoundedCornerShape(14.dp)
            val cs = MaterialTheme.colorScheme
            Surface(
                shape = shape,
                color = cs.surfaceContainerLow,
                contentColor = cs.onSurface,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.width(68.dp).animateItem(),
            ) {
                Column(
                    Modifier.clip(shape).clickable { state.add(c.slug) }.padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    GameIcon(c.icon, 46.dp)
                    Spacer(Modifier.size(5.dp))
                    Text(c.name, style = MaterialTheme.typography.labelSmall, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun EnemyChips(state: CounterState, bySlug: Map<String, Champion>) {
    if (state.enemies.isEmpty()) return
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(state.enemies, key = { it }) { slug ->
            val name = bySlug[slug]?.name ?: slug
            InputChip(
                selected = false,
                onClick = { state.remove(slug) },
                modifier = Modifier.animateItem(),
                label = { Text(name, style = MaterialTheme.typography.labelMedium) },
                avatar = { GameIcon(bySlug[slug]?.icon.orEmpty(), 24.dp) },
                trailingIcon = { Icon(Icons.Outlined.Close, stringResource(R.string.remove_x, name), Modifier.size(16.dp)) },
            )
        }
    }
}

@Composable
private fun Results(
    state: CounterState,
    champions: List<Champion>,
    bySlug: Map<String, Champion>,
    compact: Boolean,
    onOpen: ((Champion) -> Unit)?,
) {
    when {
        champions.isEmpty() -> Hint(stringResource(R.string.loading_champions))
        state.enemies.isEmpty() -> Hint(stringResource(R.string.counter_hint))
        else -> {
            val loaded = state.enemies.mapNotNull { state.guides[it] }
            if (loaded.size < state.enemies.size && state.errors.isEmpty()) {
                LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape))
            }
            state.errors.forEach { (slug, e) -> Hint(stringResource(R.string.guide_failed, bySlug[slug]?.name ?: slug, e), error = true) }
            if (loaded.isEmpty()) return
            val picks = remember(loaded, state.lane, champions) { CounterPicker.suggest(loaded, state.lane, champions) }
            Text(
                stringResource(R.string.best_picks_for, laneName(state.lane)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (picks.isEmpty()) Hint(stringResource(R.string.no_counters_listed))
            picks.take(if (compact) 6 else 8).forEach { s -> PickRow(s, state, bySlug, onOpen) }
        }
    }
}

@Composable
private fun PickRow(s: Suggestion, state: CounterState, bySlug: Map<String, Champion>, onOpen: ((Champion) -> Unit)?) {
    val cs = MaterialTheme.colorScheme
    val champ = bySlug[s.pick.slug]
    val shape = RoundedCornerShape(18.dp)
    val details = buildList {
        add(stringResource(R.string.pick_counters, s.counters.joinToString(", ")))
        s.pick.lane?.takeIf { it != state.lane }?.let { add(stringResource(R.string.pick_plays_lane, laneName(it))) }
        champ?.winIn(state.lane)?.takeIf { it > 0 }?.let { add(stringResource(R.string.win_rate, it)) }
    }
    Surface(
        shape = shape,
        color = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth()
                .then(if (onOpen != null && champ != null) Modifier.clip(shape).clickable { onOpen(champ) } else Modifier)
                .heightIn(min = 64.dp).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GameIcon(champ?.icon ?: s.pick.icon, 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(s.pick.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                Text(
                    details.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun Hint(text: String, error: Boolean = false) = Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
)

private const val MAX_MATCHES = 8
