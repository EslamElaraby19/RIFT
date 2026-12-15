package com.pixelbytes.riftcoach.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Fixed tier badge colours (S+ hot → C cool), the same in every theme so tiers read at a glance. */
@Composable
fun tierColor(tier: String): Color = when (tier) {
    "S+" -> Color(0xFFF87171)
    "S" -> Color(0xFFFB923C)
    "A" -> Color(0xFFFACC15)
    "B" -> Color(0xFF4ADE80)
    "C" -> Color(0xFF60A5FA)
    else -> MaterialTheme.colorScheme.outline
}

/** Tier-list trend arrows. */
val TrendUp = Color(0xFF4ADE80)
val TrendDown = Color(0xFFF87171)
