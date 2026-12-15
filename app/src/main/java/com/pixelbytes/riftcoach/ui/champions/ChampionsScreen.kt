package com.pixelbytes.riftcoach.ui.champions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewComfy
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.pixelbytes.riftcoach.R
import com.pixelbytes.riftcoach.ui.components.EmptyState
import com.pixelbytes.riftcoach.ui.components.SearchField
import com.pixelbytes.riftcoach.ui.main.MainViewModel

/** Searchable champion grid; the size button cycles 3/4/5 per row. Tapping opens the champion sheet. */
@Composable
fun ChampionsScreen(vm: MainViewModel) {
    val cs = MaterialTheme.colorScheme
    val champions = vm.data.champions
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(query, champions) { champions.filter { it.name.contains(query.trim(), ignoreCase = true) } }
    val small = vm.gridColumns >= 5
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            SearchField(query, { query = it }, stringResource(R.string.search_champions, champions.size), Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            FilledTonalIconButton(
                vm::cycleGridColumns,
                Modifier.size(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(
                    when (vm.gridColumns) {
                        3 -> Icons.Outlined.GridView
                        4 -> Icons.Outlined.Apps
                        else -> Icons.Outlined.ViewComfy
                    },
                    stringResource(R.string.grid_size, vm.gridColumns),
                )
            }
        }
        if (champions.isEmpty()) EmptyState(Icons.Outlined.GridView, stringResource(R.string.loading_champions))
        LazyVerticalGrid(
            GridCells.Fixed(vm.gridColumns),
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 14.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(if (small) 7.dp else 11.dp),
            verticalArrangement = Arrangement.spacedBy(if (small) 9.dp else 13.dp),
        ) {
            items(shown, key = { it.slug }) { c ->
                val shape = RoundedCornerShape(if (small) 12.dp else 17.dp)
                Surface(
                    shape = shape,
                    modifier = Modifier.animateItem(),
                    color = cs.surfaceContainerLow,
                    contentColor = cs.onSurface,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Column(
                        Modifier.clip(shape).clickable { vm.openChampion(c) }.padding(if (small) 4.dp else 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AsyncImage(
                            c.icon, null,
                            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(if (small) 9.dp else 12.dp))
                                .background(cs.surfaceContainerHigh),
                        )
                        Spacer(Modifier.height(if (small) 5.dp else 7.dp))
                        Text(
                            c.name,
                            style = if (small) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                        if (!small) Spacer(Modifier.height(3.dp))
                    }
                }
            }
        }
    }
}
