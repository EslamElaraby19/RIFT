package com.pixelbytes.riftcoach

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val LANES = listOf("Baron", "Jungle", "Mid", "Dragon", "Support")
const val SOURCE_NOTE = "Builds, counters, items, tiers and win rates come from WildRiftFire.com. RIFT is not affiliated with WildRiftFire, MOBAFire or Riot Games."

@Composable
fun ChampIcon(url: String, size: Dp, modifier: Modifier = Modifier) = AsyncImage(
    url, null,
    modifier.size(size).clip(RoundedCornerShape(size / 4)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
)

/** Loads guides for [slugs] off the main thread; failed ones are reported in the second map. */
@Composable
fun rememberGuides(store: Store, slugs: List<String>): Pair<Map<String, Guide>, Map<String, String>> {
    val guides = remember { mutableStateMapOf<String, Guide>() }
    val errors = remember { mutableStateMapOf<String, String>() }
    slugs.forEach { slug ->
        LaunchedEffect(slug) {
            if (slug in guides) return@LaunchedEffect
            errors.remove(slug)
            runCatching { withContext(Dispatchers.IO) { store.guide(slug) } }
                .onSuccess { guides[slug] = it }.onFailure { errors[slug] = it.message ?: "Couldn't load" }
        }
    }
    return guides to errors
}

/**
 * Enemy picker → best counter picks for my lane. Shared by the Coach tab and the floating panel.
 * [enemies] is hoisted so a screenshot scan can fill it; [onScan] shows the scan button when set.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CounterPanel(
    store: Store, champs: List<Champ>, enemies: MutableState<List<String>>, compact: Boolean,
    onScan: (() -> Unit)?, scanStatus: String, onOpen: ((Champ) -> Unit)?,
) {
    val bySlug = remember(champs) { champs.associateBy { it.slug } }
    var lane by remember { mutableStateOf(store.role) }
    var q by remember { mutableStateOf("") }
    val (guides, errors) = rememberGuides(store, enemies.value)
    val gap = if (compact) 8.dp else 14.dp

    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        // Search first: in the floating panel it must stay above the keyboard.
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                q, { q = it }, Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(16.dp),
                placeholder = { Text(if (enemies.value.size >= 5) "Enemy team is full" else "Add an enemy") },
                leadingIcon = { Icon(Icons.Outlined.PersonAdd, null) }, enabled = enemies.value.size < 5,
                trailingIcon = { if (q.isNotEmpty()) IconButton({ q = "" }) { Icon(Icons.Outlined.Close, "Clear") } },
            )
            if (onScan != null) {
                Spacer(Modifier.width(8.dp))
                FilledTonalIconButton(onScan, Modifier.size(52.dp)) { Icon(Icons.Outlined.DocumentScanner, "Read enemy names from a screenshot") }
            }
        }
        if (scanStatus.isNotEmpty()) Hint(scanStatus)
        val matches = remember(q, champs, enemies.value) {
            if (q.isBlank()) emptyList()
            else champs.filter { it.slug !in enemies.value && it.name.contains(q.trim(), ignoreCase = true) }
                .sortedByDescending { it.name.startsWith(q.trim(), ignoreCase = true) }.take(8)
        }
        if (matches.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(matches, key = { it.slug }) { c ->
                Column(
                    Modifier.width(64.dp).clip(RoundedCornerShape(12.dp)).clickable { enemies.value = enemies.value + c.slug; q = "" }.padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ChampIcon(c.icon, 48.dp)
                    Text(c.name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (enemies.value.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(enemies.value, key = { it }) { slug ->
                val c = bySlug[slug]
                InputChip(
                    selected = false, onClick = { enemies.value = enemies.value - slug },
                    label = { Text(c?.name ?: slug) },
                    avatar = { ChampIcon(c?.icon.orEmpty(), 24.dp) },
                    trailingIcon = { Icon(Icons.Outlined.Close, "Remove ${c?.name}", Modifier.size(16.dp)) },
                )
            }
        }

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            LANES.forEachIndexed { i, r ->
                SegmentedButton(lane == r, { lane = r; store.role = r }, SegmentedButtonDefaults.itemShape(i, LANES.size), icon = {}) {
                    Text(r, maxLines = 1, softWrap = false, style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium)
                }
            }
        }

        when {
            champs.isEmpty() -> Hint("Loading champions from WildRiftFire…")
            enemies.value.isEmpty() -> Hint("Add the enemies you see in champion select, or scan a screenshot. Picks update as you add them.")
            else -> {
                val loaded = enemies.value.mapNotNull { guides[it] }
                if (loaded.size < enemies.value.size && errors.isEmpty()) LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape))
                errors.forEach { (slug, e) -> Hint("${bySlug[slug]?.name ?: slug}: $e", error = true) }
                val picks = remember(loaded, lane, champs) { WildRiftFire.suggest(loaded, lane, champs) }
                if (loaded.isNotEmpty()) {
                    Text("Best picks for $lane", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (picks.isEmpty()) Hint("WildRiftFire lists no counters for these champions.")
                    picks.take(if (compact) 6 else 8).forEach { (p, beats) ->
                        val c = bySlug[p.slug]
                        val win = c?.roles?.firstOrNull { it.lane == lane }?.win
                        PickRow(
                            icon = c?.icon ?: p.icon, name = p.name,
                            sub = buildString {
                                append("Counters ${beats.joinToString(", ")}")
                                if (p.lane.isNotEmpty() && p.lane != lane) append(" · plays ${p.lane}")
                                if (win != null && win > 0) append(" · ${"%.1f".format(win)}% win")
                            },
                            onClick = if (onOpen != null && c != null) ({ onOpen(c) }) else null,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Hint(text: String, error: Boolean = false) = Text(
    text, style = MaterialTheme.typography.bodyMedium,
    color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
fun PickRow(icon: String, name: String, sub: String, onClick: (() -> Unit)?) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .heightIn(min = 56.dp).padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    ChampIcon(icon, 44.dp)
    Spacer(Modifier.width(12.dp))
    Column(Modifier.weight(1f)) {
        Text(name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

// ---------- Champion page ----------

/** Everything WildRiftFire has on one champion, laid out as cards of icons like its guide pages. */
@Composable
fun ChampionDetail(store: Store, champ: Champ, champs: List<Champ>, onOpen: (Champ) -> Unit) {
    val (guides, errors) = rememberGuides(store, listOf(champ.slug))
    val g = guides[champ.slug]
    val bySlug = remember(champs) { champs.associateBy { it.slug } }
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChampIcon(champ.icon, 72.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(champ.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                if (!g?.tier.isNullOrEmpty()) Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text("Tier ${g!!.tier}", Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
        if (champ.roles.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            champ.roles.forEach { r ->
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(r.lane, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text("${"%.1f".format(r.win)}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("win · ${"%.1f".format(r.pick)}% pick · ${"%.1f".format(r.ban)}% ban", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        when {
            errors[champ.slug] != null -> Hint("Couldn't load the guide: ${errors[champ.slug]}", error = true)
            g == null -> LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape))
            else -> {
                val sections = g.build.associateBy { it.heading }
                val buildOrder = listOf("Starting Item", "Core Items", "Boots", "Final Build")
                Card("Item build") {
                    buildOrder.mapNotNull { sections[it] }.forEach { s -> IconStrip(s.heading, s.entries) }
                }
                val spellRunes = listOfNotNull(sections["Summoner Spells"], sections["Runes"])
                if (spellRunes.isNotEmpty()) Card("Spells & runes") { spellRunes.forEach { IconStrip(it.heading, it.entries) } }
                if (g.skillRows.isNotEmpty()) Card("Skill order") { SkillGrid(g) }
                val situational = g.build.filter { it.heading.startsWith("vs ", ignoreCase = true) }
                if (situational.isNotEmpty()) Card("Situational items") { situational.forEach { IconStrip(it.heading, it.entries) } }
                if (g.counters.isNotEmpty()) Card("Countered by") { PickStrip(g.counters, bySlug, onOpen) }
                if (g.synergies.isNotEmpty()) Card("Good with") { PickStrip(g.synergies, bySlug, onOpen) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(SOURCE_NOTE, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton({ uri.openUri("${WildRiftFire.SITE}/guide/${champ.slug}") }) { Icon(Icons.Outlined.OpenInNew, "Open full guide on WildRiftFire") }
        }
    }
}

@Composable
private fun Card(title: String, content: @Composable ColumnScope.() -> Unit) = Surface(
    shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth(),
) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        content()
    }
}

/** A labelled set of icons with names under them (items, runes, spells); wraps so nothing hides off-screen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconStrip(label: String, entries: List<Entry>) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        entries.forEach { e ->
            Column(Modifier.width(58.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ChampIcon(e.icon, 44.dp)
                Text(
                    e.name, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                    maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** 4 ability rows × 15 levels, the point taken at each level filled in the accent colour. */
@Composable
private fun SkillGrid(g: Guide) {
    val keys = listOf("Q", "W", "E", "R")
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        g.skillRows.forEachIndexed { r, row ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChampIcon(row.icon, 28.dp)
                Spacer(Modifier.width(6.dp))
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    (1..15).forEach { lvl ->
                        val lit = lvl in row.levels
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(4.dp))
                                .background(if (lit) cs.primary else cs.surfaceContainerHighest),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (lit) Text(keys.getOrElse(r) { "" }, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = cs.onPrimary)
                        }
                    }
                }
            }
        }
        Text(
            g.skillRows.joinToString("  ·  ") { "${keys.getOrElse(g.skillRows.indexOf(it)) { "" }} ${it.name}" },
            style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant,
        )
    }
}

@Composable
private fun PickStrip(picks: List<Pick>, bySlug: Map<String, Champ>, onOpen: (Champ) -> Unit) =
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        picks.forEach { p ->
            val c = bySlug[p.slug]
            Column(
                Modifier.width(72.dp).clip(RoundedCornerShape(12.dp)).clickable(enabled = c != null) { c?.let(onOpen) }.padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ChampIcon(c?.icon ?: p.icon, 52.dp)
                Text(p.name, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (p.lane.isNotEmpty()) Text(p.lane, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
