package com.pixelbytes.riftcoach.ui.champions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pixelbytes.riftcoach.R
import com.pixelbytes.riftcoach.data.model.Champion
import com.pixelbytes.riftcoach.data.model.Guide
import com.pixelbytes.riftcoach.data.model.RoleStat
import com.pixelbytes.riftcoach.data.remote.WildRiftFireParser
import com.pixelbytes.riftcoach.ui.components.GameIcon
import com.pixelbytes.riftcoach.ui.components.SourceNote
import com.pixelbytes.riftcoach.ui.components.laneName
import com.pixelbytes.riftcoach.ui.main.ChampionDetailState

/** Everything WildRiftFire has on one champion, laid out as cards of icons like its guide pages. */
@Composable
fun ChampionSheet(state: ChampionDetailState, champions: List<Champion>, onOpen: (Champion) -> Unit) {
    val champ = state.champion
    val bySlug = remember(champions) { champions.associateBy { it.slug } }
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Header(champ, state.guide?.tier)
        if (champ.roles.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { champ.roles.forEach { LaneStat(it, Modifier.weight(1f)) } }
        }
        val guide = state.guide
        when {
            state.error != null -> Text(stringResource(R.string.guide_load_failed, state.error), color = MaterialTheme.colorScheme.error)
            guide == null -> LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape))
            else -> GuideCards(guide, bySlug, onOpen)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            SourceNote(Modifier.weight(1f))
            IconButton({ uri.openUri(WildRiftFireParser.guideUrl(champ.slug)) }) {
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, stringResource(R.string.open_full_guide))
            }
        }
    }
}

@Composable
private fun Header(champ: Champion, tier: String?) = Row(verticalAlignment = Alignment.CenterVertically) {
    GameIcon(champ.icon, 72.dp)
    Spacer(Modifier.width(16.dp))
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(champ.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        if (!tier.isNullOrEmpty()) {
            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    stringResource(R.string.tier_x, tier),
                    Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun LaneStat(r: RoleStat, modifier: Modifier) = Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier = modifier,
) {
    Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(laneName(r.lane), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.percent, r.win), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            stringResource(R.string.win_pick_ban, r.pick, r.ban),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The guide cards in the order the sheet shows them. */
@Composable
private fun GuideCards(g: Guide, bySlug: Map<String, Champion>, onOpen: (Champion) -> Unit) {
    val sections = g.build.associateBy { it.heading }
    val build = BUILD_HEADINGS.mapNotNull { sections[it] }
    if (build.isNotEmpty()) GuideCard(stringResource(R.string.item_build)) { build.forEach { IconStrip(it) } }
    val spellsAndRunes = SPELL_HEADINGS.mapNotNull { sections[it] }
    if (spellsAndRunes.isNotEmpty()) GuideCard(stringResource(R.string.spells_and_runes)) { spellsAndRunes.forEach { IconStrip(it) } }
    if (g.skillRows.isNotEmpty()) GuideCard(stringResource(R.string.skill_order)) { SkillGrid(g.skillRows) }
    val situational = g.build.filter { it.heading.startsWith("vs ", ignoreCase = true) }
    if (situational.isNotEmpty()) GuideCard(stringResource(R.string.situational_items)) { situational.forEach { IconStrip(it) } }
    if (g.counters.isNotEmpty()) GuideCard(stringResource(R.string.countered_by)) { PickStrip(g.counters, bySlug, onOpen) }
    if (g.synergies.isNotEmpty()) GuideCard(stringResource(R.string.good_with)) { PickStrip(g.synergies, bySlug, onOpen) }
}
