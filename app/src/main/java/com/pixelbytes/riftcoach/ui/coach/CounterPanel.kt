package com.pixelbytes.riftcoach.ui.coach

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
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
    val bySlug = remember(champions) { champions.associateBy { it.slug } }
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 14.dp)) {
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
                FilledTonalIconButton(onScan, Modifier.size(52.dp)) {
                    Icon(Icons.Outlined.DocumentScanner, stringResource(R.string.scan_screenshot))
                }
            }
        }
        scanStatusText(state.scan, bySlug)?.let { Hint(it, error = state.scan is ScanStatus.Failed) }
        Matches(state, champions)
        EnemyChips(state, bySlug)
        LanePicker(state.lane, state::selectLane, small = compact)
        Results(state, champions, bySlug, compact, onOpen)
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
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(matches, key = { it.slug }) { c ->
            Column(
                Modifier.width(64.dp).clip(RoundedCornerShape(12.dp)).clickable { state.add(c.slug) }.padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                GameIcon(c.icon, 48.dp)
                Text(c.name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                label = { Text(name) },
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
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            if (picks.isEmpty()) Hint(stringResource(R.string.no_counters_listed))
            picks.take(if (compact) 6 else 8).forEach { s -> PickRow(s, state, bySlug, onOpen) }
        }
    }
}

@Composable
private fun PickRow(s: Suggestion, state: CounterState, bySlug: Map<String, Champion>, onOpen: ((Champion) -> Unit)?) {
    val champ = bySlug[s.pick.slug]
    val details = buildList {
        add(stringResource(R.string.pick_counters, s.counters.joinToString(", ")))
        s.pick.lane?.takeIf { it != state.lane }?.let { add(stringResource(R.string.pick_plays_lane, laneName(it))) }
        champ?.winIn(state.lane)?.takeIf { it > 0 }?.let { add(stringResource(R.string.win_rate, it)) }
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .then(if (onOpen != null && champ != null) Modifier.clickable { onOpen(champ) } else Modifier)
            .heightIn(min = 56.dp).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GameIcon(champ?.icon ?: s.pick.icon, 44.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(s.pick.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                details.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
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
