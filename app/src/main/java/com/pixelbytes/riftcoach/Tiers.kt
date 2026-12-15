package com.pixelbytes.riftcoach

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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ArrowDropUp
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/** Minimal floating pill: icons only, the selected tab grows to show its label. */
@Composable
fun <T> FloatingNav(tabs: List<T>, selected: T, icon: (T) -> ImageVector, label: (T) -> String, onSelect: (T) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp, top = 4.dp), contentAlignment = Alignment.Center) {
        Surface(
            shape = CircleShape, color = cs.surfaceContainerHigh, shadowElevation = 10.dp,
            border = BorderStroke(1.dp, cs.outlineVariant),
        ) {
            Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                tabs.forEach { t ->
                    val on = t == selected
                    val bg by animateColorAsState(if (on) cs.primary else Color.Transparent, tween(200), label = "navbg")
                    val fg by animateColorAsState(if (on) cs.onPrimary else cs.onSurfaceVariant, tween(200), label = "navfg")
                    Row(
                        Modifier.clip(CircleShape).background(bg)
                            .clickable(role = Role.Tab) { onSelect(t) }.semantics { this.selected = on }
                            .heightIn(min = 48.dp).padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(icon(t), label(t), Modifier.size(22.dp), tint = fg)
                        AnimatedVisibility(on, enter = fadeIn(tween(200)) + expandHorizontally(tween(200)), exit = fadeOut(tween(120)) + shrinkHorizontally(tween(150))) {
                            Text(label(t), Modifier.padding(start = 8.dp), color = fg, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

private val TIER_ORDER = listOf("S+", "S", "A", "B", "C", "D")

@Composable
private fun tierColor(tier: String) = when (tier) {
    "S+" -> Color(0xFFF87171); "S" -> Color(0xFFFB923C); "A" -> Color(0xFFFACC15)
    "B" -> Color(0xFF4ADE80); "C" -> Color(0xFF60A5FA); else -> MaterialTheme.colorScheme.outline
}

/** WildRiftFire's tier list, filterable by lane, grouped S+ → C. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TiersTab(tiers: List<TierEntry>, champs: List<Champ>, compact: Boolean = false, onOpen: ((Champ) -> Unit)?) {
    var lane by rememberSaveable { mutableStateOf("All") }
    val bySlug = remember(champs) { champs.associateBy { it.slug } }
    val shown = remember(tiers, lane) { tiers.filter { lane == "All" || it.lane == lane }.groupBy { it.tier } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = if (compact) 0.dp else 20.dp, vertical = if (compact) 4.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
        if (!compact) item {
            Text("Tier list", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text("By WildRiftFire for the current patch. Arrows show champions that moved this patch.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All") + LANES) { l -> FilterChip(lane == l, { lane = l }, { Text(l) }) }
            }
        }
        if (tiers.isEmpty()) item {
            Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.Leaderboard, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(12.dp))
                Text("Loading the tier list from WildRiftFire…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        TIER_ORDER.filter { it in shown }.forEach { tier ->
            item(key = tier) {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(Modifier.fillMaxWidth().padding(12.dp)) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(tierColor(tier)), contentAlignment = Alignment.Center) {
                            Text(tier, fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF14110A))
                        }
                        Spacer(Modifier.width(12.dp))
                        FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            shown.getValue(tier).forEach { e -> TierChamp(e, bySlug[e.slug], showLane = lane == "All", onOpen) }
                        }
                    }
                }
            }
        }
        if (!compact) item { Text(SOURCE_NOTE, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun TierChamp(e: TierEntry, champ: Champ?, showLane: Boolean, onOpen: ((Champ) -> Unit)?) {
    Column(
        Modifier.width(56.dp).clip(RoundedCornerShape(10.dp)).clickable(enabled = champ != null && onOpen != null) { champ?.let { onOpen?.invoke(it) } },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            ChampIcon(champ?.icon ?: "https://www.mobafire.com/images/champion/square/${e.slug}.png", 52.dp)
            if (e.keystone.isNotEmpty()) AsyncImage(
                e.keystone, null,
                Modifier.align(Alignment.BottomEnd).offset(4.dp, 4.dp).size(20.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
            )
            if (e.delta != 0) Icon(
                if (e.delta > 0) Icons.Outlined.ArrowDropUp else Icons.Outlined.ArrowDropDown,
                if (e.delta > 0) "Moved up" else "Moved down",
                Modifier.align(Alignment.TopEnd).offset(6.dp, (-6).dp).size(22.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
                tint = if (e.delta > 0) Color(0xFF4ADE80) else Color(0xFFF87171),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(e.name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (showLane) Text(e.lane, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.primary)
    }
}
