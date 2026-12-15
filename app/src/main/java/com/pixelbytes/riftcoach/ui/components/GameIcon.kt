package com.pixelbytes.riftcoach.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import coil.compose.AsyncImage

/** A square game image (champion, item, rune, ability) with rounded corners and a placeholder fill while it loads. */
@Composable
fun GameIcon(url: String, size: Dp, modifier: Modifier = Modifier, contentDescription: String? = null) = AsyncImage(
    model = url,
    contentDescription = contentDescription,
    modifier = modifier.size(size).clip(RoundedCornerShape(size / 4)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
)
