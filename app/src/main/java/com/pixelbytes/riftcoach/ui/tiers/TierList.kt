package com.pixelbytes.riftcoach.ui.tiers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ArrowDropUp
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.pixelbytes.riftcoach.R
import com.pixelbytes.riftcoach.data.model.Champion
import com.pixelbytes.riftcoach.data.model.Lane
import com.pixelbytes.riftcoach.data.model.TierEntry
import com.pixelbytes.riftcoach.ui.components.EmptyState
import com.pixelbytes.riftcoach.ui.components.GameIcon
import com.pixelbytes.riftcoach.ui.components.SourceNote
import com.pixelbytes.riftcoach.ui.components.laneName
import com.pixelbytes.riftcoach.ui.theme.DisplayFamily
import com.pixelbytes.riftcoach.ui.theme.OnAccent
import com.pixelbytes.riftcoach.ui.theme.trendDown
import com.pixelbytes.riftcoach.ui.theme.trendUp
import com.pixelbytes.riftcoach.ui.theme.tierColor

/**
 * WildRiftFire's tier list grouped S+ → C, filterable by lane. Used by the Tiers tab and, with
 * [compact] (no title or footer), by the bubble. [onOpen] null makes champions plain.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TierList(tiers: List<TierEntry>, champions: List<Champion>, compact: Boolean, onOpen: ((Champion) -> Unit)?) {
    var lane by rememberSaveable { mutableStateOf<Lane?>(null) }
    val bySlug = remember(champions) { champions.associateBy { it.slug } }
    val shown = remember(tiers, lane) { tiers.filter { lane == null || it.lane == lane }.groupBy { it.tier } }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = if (compact) 0.dp else 20.dp, vertical = if (compact) 4.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
    ) {
        if (!compact) item {
            val cs = MaterialTheme.colorScheme
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.tier_list),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground,
                )
                Text(stringResource(R.string.tier_list_subtitle), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { LaneChip(stringResource(R.string.all), lane == null) { lane = null } }
                items(Lane.entries) { l -> LaneChip(laneName(l), lane == l) { lane = l } }
            }
        }
        if (tiers.isEmpty()) item { EmptyState(Icons.Outlined.Leaderboard, stringResource(R.string.loading_tiers)) }
        TIER_ORDER.filter { it in shown }.forEach { tier ->
            item(key = tier) { TierRow(tier, shown.getValue(tier), bySlug, showLane = lane == null, onOpen) }
        }
        if (!compact) item { SourceNote() }
    }
}

@Composable
private fun LaneChip(label: String, selected: Boolean, onClick: () -> Unit) = FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TierRow(tier: String, entries: List<TierEntry>, bySlug: Map<String, Champion>, showLane: Boolean, onOpen: ((Champion) -> Unit)?) {
    val cs = MaterialTheme.colorScheme
    val color = tierColor(tier)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = color.copy(alpha = 0.07f).compositeOver(cs.surfaceContainer),
        contentColor = cs.onSurface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.22f)),
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp)) {
            Box(
                Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(color, color.copy(alpha = 0.74f)))),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    tier,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayFamily, letterSpacing = 0.sp),
                    fontWeight = FontWeight.Black,
                    fontSize = 19.sp,
                    lineHeight = 24.sp,
                    color = OnAccent,
                )
            }
            Spacer(Modifier.width(12.dp))
            FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                entries.forEach { TierChampion(it, bySlug[it.slug], showLane, onOpen) }
            }
        }
    }
}

@Composable
private fun TierChampion(e: TierEntry, champion: Champion?, showLane: Boolean, onOpen: ((Champion) -> Unit)?) {
    Column(
        Modifier.width(56.dp).clip(RoundedCornerShape(10.dp))
            .clickable(enabled = champion != null && onOpen != null) { champion?.let { onOpen?.invoke(it) } },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            GameIcon(champion?.icon.orEmpty(), 52.dp)
            if (e.keystone.isNotEmpty()) {
                AsyncImage(
                    e.keystone, null,
                    Modifier.align(Alignment.BottomEnd).offset(4.dp, 4.dp).size(20.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
                )
            }
            if (e.delta != 0) {
                Icon(
                    if (e.delta > 0) Icons.Outlined.ArrowDropUp else Icons.Outlined.ArrowDropDown,
                    stringResource(if (e.delta > 0) R.string.moved_up else R.string.moved_down),
                    Modifier.align(Alignment.TopEnd).offset(6.dp, (-6).dp).size(22.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
                    tint = if (e.delta > 0) trendUp() else trendDown(),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            e.name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (showLane && e.lane != null) {
            Text(laneName(e.lane), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.primary)
        }
    }
}

private val TIER_ORDER = listOf("S+", "S", "A", "B", "C", "D")
