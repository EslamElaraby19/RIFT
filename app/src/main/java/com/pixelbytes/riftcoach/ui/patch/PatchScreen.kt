package com.pixelbytes.riftcoach.ui.patch

import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pixelbytes.riftcoach.R
import com.pixelbytes.riftcoach.data.model.PatchPost
import com.pixelbytes.riftcoach.ui.components.EmptyState
import com.pixelbytes.riftcoach.ui.components.SourceNote
import com.pixelbytes.riftcoach.ui.main.MainViewModel

/** Official patch notes (links out), the refresh button and when data was last synced. */
@Composable
fun PatchScreen(vm: MainViewModel) {
    val posts = vm.data.patches
    val uri = LocalUriHandler.current
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        item { Header(posts.firstOrNull(), vm.data.syncedAt, vm.syncing, vm::sync) }
        vm.syncError?.let { e ->
            item { Text(stringResource(R.string.refresh_failed, e), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        }
        item {
            Text(
                stringResource(R.string.patch_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        if (posts.isEmpty() && !vm.syncing) item { EmptyState(Icons.AutoMirrored.Outlined.Article, stringResource(R.string.patch_empty)) }
        items(posts, key = { it.url }) { PostRow(it) { uri.openUri(it.url) } }
        item { SourceNote(Modifier.padding(top = 8.dp)) }
    }
}

@Composable
private fun Header(latest: PatchPost?, syncedAt: Long, syncing: Boolean, onSync: () -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) {
        val version = latest?.title?.substringAfterLast("Patch Notes ", "")?.takeIf { it.isNotBlank() }
        Text(
            if (version != null) stringResource(R.string.patch_x, version) else stringResource(R.string.patch),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            when {
                syncedAt == 0L -> stringResource(R.string.not_synced)
                System.currentTimeMillis() - syncedAt < DateUtils.MINUTE_IN_MILLIS -> stringResource(R.string.updated_just_now)
                else -> stringResource(R.string.updated_x, DateUtils.getRelativeTimeSpanString(syncedAt).toString())
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
        if (syncing) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        } else {
            FilledTonalIconButton(onSync, Modifier.size(44.dp)) {
                Icon(Icons.Outlined.Refresh, stringResource(R.string.refresh_data), Modifier.size(21.dp))
            }
        }
    }
}

@Composable
private fun PostRow(p: PatchPost, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Surface(
        shape = shape,
        color = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().clip(shape).clickable(onClick = onClick)
                .heightIn(min = 64.dp).padding(start = 16.dp, end = 12.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                // Post titles are the official site's English text.
                Text(
                    p.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(p.date.take(10), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            }
            Spacer(Modifier.width(10.dp))
            Surface(shape = CircleShape, color = cs.surfaceContainerHigh) {
                Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.size(16.dp), tint = cs.primary)
                }
            }
        }
    }
}
