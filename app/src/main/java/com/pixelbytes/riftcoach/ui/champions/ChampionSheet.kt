package com.pixelbytes.riftcoach.ui.champions

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
    // animateContentSize: the sheet grows smoothly when the guide arrives instead of jumping.
    Column(Modifier.fillMaxWidth().animateContentSize().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Header(champ, state.guide?.tier)
        if (champ.roles.isNotEmpty()) {
            LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(champ.roles, key = { it.lane }) { r -> LaneStat(r) }
            }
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
private fun Header(champ: Champion, tier: String?) {
    val cs = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        GameIcon(champ.icon, 76.dp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(champ.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = cs.onSurface)
            if (!tier.isNullOrEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = cs.primaryContainer,
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
                ) {
                    Text(
                        stringResource(R.string.tier_x, tier),
                        Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onPrimaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun LaneStat(r: RoleStat) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.width(156.dp),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(laneName(r.lane), style = MaterialTheme.typography.labelLarge, color = cs.primary, fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(R.string.percent, r.win),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
            )
            Text(
                stringResource(R.string.win_pick_ban, r.pick, r.ban),
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 2,
            )
        }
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
