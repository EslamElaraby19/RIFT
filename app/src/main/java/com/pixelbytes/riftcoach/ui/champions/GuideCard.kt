package com.pixelbytes.riftcoach.ui.champions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixelbytes.riftcoach.R
import com.pixelbytes.riftcoach.data.model.BuildSection
import com.pixelbytes.riftcoach.data.model.Champion
import com.pixelbytes.riftcoach.data.model.Pick
import com.pixelbytes.riftcoach.data.model.SkillRow
import com.pixelbytes.riftcoach.ui.components.GameIcon
import com.pixelbytes.riftcoach.ui.components.laneName

/** WildRiftFire's build headings, in the order the sheet shows them. They are the site's English text. */
internal val BUILD_HEADINGS = listOf("Starting Item", "Core Items", "Boots", "Final Build")
internal val SPELL_HEADINGS = listOf("Summoner Spells", "Runes")

/** A titled card on the champion sheet. */
@Composable
internal fun GuideCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainer,
        contentColor = cs.onSurface,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(width = 4.dp, height = 16.dp).clip(RoundedCornerShape(2.dp)).background(cs.primary))
                Spacer(Modifier.width(9.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
            }
            content()
        }
    }
}

/** A section's heading and its icons with names under them; wraps so nothing hides off-screen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IconStrip(section: BuildSection) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(headingText(section.heading), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        section.entries.forEach { e ->
            Column(Modifier.width(58.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                GameIcon(e.icon, 44.dp)
                Text(
                    e.name,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Ability rows × 15 levels; the level a point goes in is filled with the ability's key. */
@Composable
internal fun SkillGrid(rows: List<SkillRow>) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        rows.forEachIndexed { r, row ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                GameIcon(row.icon, 28.dp, contentDescription = row.name)
                Spacer(Modifier.width(6.dp))
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    (1..MAX_LEVEL).forEach { level ->
                        val lit = level in row.levels
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(4.dp))
                                .background(if (lit) cs.primary else cs.surfaceContainerHighest),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (lit) Text(ABILITY_KEYS.getOrElse(r) { "" }, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = cs.onPrimary)
                        }
                    }
                }
            }
        }
        Text(
            rows.mapIndexed { i, row -> "${ABILITY_KEYS.getOrElse(i) { "" }} ${row.name}" }.joinToString("  ·  "),
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
        )
    }
}

/** Champions (counters or synergies) as tappable icons with their lane; wraps when there are many. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PickStrip(picks: List<Pick>, bySlug: Map<String, Champion>, onOpen: (Champion) -> Unit) =
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        picks.forEach { p ->
            val c = bySlug[p.slug]
            Column(
                Modifier.width(72.dp).clip(RoundedCornerShape(12.dp)).clickable(enabled = c != null) { c?.let(onOpen) }.padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                GameIcon(c?.icon ?: p.icon, 52.dp)
                Text(
                    p.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                p.lane?.let { Text(laneName(it), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }

/** Our translation of a known site heading; unknown ones (situational "vs …") show as the site wrote them. */
@Composable
private fun headingText(heading: String): String = when (heading) {
    "Starting Item" -> stringResource(R.string.build_starting)
    "Core Items" -> stringResource(R.string.build_core)
    "Boots" -> stringResource(R.string.build_boots)
    "Final Build" -> stringResource(R.string.build_final)
    "Summoner Spells" -> stringResource(R.string.build_spells)
    "Runes" -> stringResource(R.string.build_runes)
    else -> heading
}

// Ability keys are the game's own button names, the same in every language.
private val ABILITY_KEYS = listOf("Q", "W", "E", "R")
private const val MAX_LEVEL = 15
