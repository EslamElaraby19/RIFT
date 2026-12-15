package com.pixelbytes.riftcoach.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pixelbytes.riftcoach.R
import com.pixelbytes.riftcoach.data.model.Lane

/** String resource for a lane's display name. */
@StringRes
fun Lane.label(): Int = when (this) {
    Lane.Baron -> R.string.lane_baron
    Lane.Jungle -> R.string.lane_jungle
    Lane.Mid -> R.string.lane_mid
    Lane.Dragon -> R.string.lane_dragon
    Lane.Support -> R.string.lane_support
}

/** A lane's display name in the current language. */
@Composable
fun laneName(lane: Lane): String = stringResource(lane.label())
