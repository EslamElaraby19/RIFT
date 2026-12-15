package com.pixelbytes.riftcoach.ui.main

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.ui.graphics.vector.ImageVector
import com.pixelbytes.riftcoach.R

/** Bottom navigation destinations, in display order. */
enum class Tab(@StringRes val label: Int, val icon: ImageVector) {
    Coach(R.string.tab_coach, Icons.Outlined.Bolt),
    Tiers(R.string.tab_tiers, Icons.Outlined.Leaderboard),
    Champions(R.string.tab_champions, Icons.Outlined.Groups),
    Items(R.string.tab_items, Icons.Outlined.Inventory2),
    Patch(R.string.tab_patch, Icons.AutoMirrored.Outlined.Article),
}
