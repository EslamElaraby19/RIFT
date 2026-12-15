package com.pixelbytes.riftcoach.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.pixelbytes.riftcoach.data.model.Lane

/** The five lanes as one segmented row. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanePicker(selected: Lane, onSelect: (Lane) -> Unit, modifier: Modifier = Modifier, small: Boolean = false) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        Lane.entries.forEachIndexed { i, lane ->
            SegmentedButton(
                selected = lane == selected,
                onClick = { onSelect(lane) },
                shape = SegmentedButtonDefaults.itemShape(i, Lane.entries.size),
                icon = {},
            ) {
                Text(
                    laneName(lane),
                    maxLines = 1,
                    softWrap = false,
                    style = if (small) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
