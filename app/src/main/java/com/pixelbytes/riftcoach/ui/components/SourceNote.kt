package com.pixelbytes.riftcoach.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.pixelbytes.riftcoach.R

/** The WildRiftFire attribution and no-affiliation disclaimer. Keep it on every screen that shows their data. */
@Composable
fun SourceNote(modifier: Modifier = Modifier) = Text(
    stringResource(R.string.source_note),
    modifier = modifier,
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)
