package com.pixelbytes.riftcoach.ui.items

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixelbytes.riftcoach.R
import com.pixelbytes.riftcoach.data.model.Item
import com.pixelbytes.riftcoach.ui.components.EmptyState
import com.pixelbytes.riftcoach.ui.components.GameIcon
import com.pixelbytes.riftcoach.ui.components.SearchField
import com.pixelbytes.riftcoach.ui.main.MainViewModel

/** Every item with its category; searchable and filterable by category. Category names are the site's own. */
@Composable
fun ItemsScreen(vm: MainViewModel) {
    val items = vm.data.items
    var query by rememberSaveable { mutableStateOf("") }
    var tag by rememberSaveable { mutableStateOf<String?>(null) }
    val tags = remember(items) { items.flatMap { it.tags }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key } }
    val shown = remember(items, query, tag) {
        items.filter { (tag == null || tag in it.tags) && it.name.contains(query.trim(), ignoreCase = true) }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        SearchField(query, { query = it }, stringResource(R.string.search_items, items.size), Modifier.fillMaxWidth().padding(top = 12.dp))
        LazyRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(tag == null, { tag = null }, { Text(stringResource(R.string.all)) }) }
            items(tags, key = { it }) { t -> FilterChip(tag == t, { tag = t }, { Text(t) }) }
        }
        if (items.isEmpty()) EmptyState(Icons.Outlined.Shield, stringResource(R.string.loading_items))
        LazyVerticalGrid(
            GridCells.Adaptive(76.dp),
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(shown, key = { it.name }) { ItemCell(it) }
        }
    }
}

@Composable
private fun ItemCell(item: Item) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    GameIcon(item.icon, 56.dp)
    Spacer(Modifier.height(4.dp))
    Text(item.name, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    Text(
        item.tags.joinToString(" · "),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
    )
}
