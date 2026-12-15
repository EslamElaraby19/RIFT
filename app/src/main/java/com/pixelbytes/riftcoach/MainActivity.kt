package com.pixelbytes.riftcoach

import android.content.Intent
import android.graphics.Color as AColor
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateUtils
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.ImageDecoder
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.lazy.LazyRow
import coil.compose.AsyncImage
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    private lateinit var store: Store

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(this)
        setContent {
            var theme by remember { mutableStateOf(ThemeState(store.themeMode, store.palette, store.amoled)) }
            val dark = isDark(theme)
            LaunchedEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(AColor.TRANSPARENT) else SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT)
                enableEdgeToEdge(bars, bars)
            }
            RiftTheme(theme) {
                App(theme) { t ->
                    theme = t
                    store.themeMode = t.mode; store.palette = t.palette; store.amoled = t.amoled
                }
            }
        }
    }

    private enum class Tab(val label: String, val icon: ImageVector) {
        Coach("Coach", Icons.Outlined.Bolt), Tiers("Tiers", Icons.Outlined.Leaderboard), Champions("Champions", Icons.Outlined.GridView),
        Items("Items", Icons.Outlined.Shield), Patch("Patch", Icons.AutoMirrored.Outlined.Article)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun App(theme: ThemeState, setTheme: (ThemeState) -> Unit) {
        var tab by rememberSaveable { mutableStateOf(Tab.Coach) }
        var settings by remember { mutableStateOf(false) }
        var detail by remember { mutableStateOf<Champ?>(null) }
        var champs by remember { mutableStateOf(store.champions) }
        var posts by remember { mutableStateOf(store.patches) }
        var syncedAt by remember { mutableLongStateOf(store.syncedAt) }
        var syncError by remember { mutableStateOf("") }
        var syncing by remember { mutableStateOf(false) }
        var bubbleOn by remember { mutableStateOf(BubbleService.running) }
        var items by remember { mutableStateOf(store.items) }
        var tiers by remember { mutableStateOf(store.tiers) }
        val enemies = remember { mutableStateOf(listOf<String>()) }
        var scanStatus by remember { mutableStateOf("") }

        val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            scanStatus = "Reading names…"
            thread {
                val r = runCatching {
                    val bmp = ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { d, _, _ -> d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE }
                    Scan.read(bmp, champs)
                }
                runOnUiThread {
                    r.onSuccess { s ->
                        enemies.value = (enemies.value + s.enemies).distinct().take(5)
                        scanStatus = scanSummary(s, champs)
                    }.onFailure { scanStatus = "Couldn't read the screenshot: ${it.message}" }
                }
            }
        }
        // Screen capture is optional: if it's declined the bubble still runs, just without its scan button.
        val capture = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            val data = r.data
            if (r.resultCode == RESULT_OK && data != null) startBubble(r.resultCode, data) else startBubble()
            bubbleOn = true; moveTaskToBack(true)
        }

        fun sync() {
            if (syncing) return
            syncing = true; syncError = ""
            thread {
                val err = runCatching { RiftData.sync(store) }.exceptionOrNull()
                runOnUiThread {
                    syncing = false
                    syncError = err?.message.orEmpty()
                    champs = store.champions; posts = store.patches; syncedAt = store.syncedAt; items = store.items; tiers = store.tiers
                }
            }
        }

        LaunchedEffect(Unit) { if (System.currentTimeMillis() - store.syncedAt > 12 * DateUtils.HOUR_IN_MILLIS || store.items.isEmpty() || store.tiers.isEmpty()) sync() }

        Scaffold(
            topBar = {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(R.drawable.ic_rift), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Text("RIFT", style = Wordmark, modifier = Modifier.weight(1f))
                    IconButton({ settings = true }) { Icon(Icons.Outlined.Settings, "Settings") }
                }
            },
            bottomBar = { FloatingNav(Tab.entries, tab, { it.icon }, { it.label }) { tab = it } },
        ) { pad ->
            Crossfade(tab, Modifier.padding(pad), animationSpec = tween(180), label = "tab") { t ->
                when (t) {
                    Tab.Coach -> CoachTab(
                        champs, enemies, bubbleOn, syncError, scanStatus, onOpen = { detail = it },
                        onScan = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    ) {
                        when {
                            bubbleOn -> { startService(Intent(this, BubbleService::class.java).setAction(BubbleService.ACTION_STOP)); bubbleOn = false }
                            !Settings.canDrawOverlays(this) ->
                                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                            // Android always asks once per session; this config skips the "one app" choice and shares the entire screen.
                            else -> capture.launch(getSystemService(MediaProjectionManager::class.java).let { if (android.os.Build.VERSION.SDK_INT >= 34) it.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay()) else it.createScreenCaptureIntent() })
                        }
                    }
                    Tab.Tiers -> TiersTab(tiers, champs) { detail = it }
                    Tab.Champions -> ChampionsTab(champs) { detail = it }
                    Tab.Items -> ItemsTab(items)
                    Tab.Patch -> PatchTab(posts, syncedAt, syncing, syncError, ::sync) { url -> startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                }
            }
        }

        if (settings) ModalBottomSheet({ settings = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            SettingsSheet(theme, setTheme)
        }
        detail?.let { c ->
            ModalBottomSheet({ detail = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                Box(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
                    ChampionDetail(store, c, champs) { detail = it }
                }
            }
        }
    }

    // ---------- Coach ----------

    @Composable
    private fun CoachTab(
        champs: List<Champ>, enemies: MutableState<List<String>>, bubbleOn: Boolean, syncError: String, scanStatus: String,
        onOpen: (Champ) -> Unit, onScan: () -> Unit, onBubble: () -> Unit,
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Hero(bubbleOn, onBubble)
            if (champs.isEmpty() && syncError.isNotEmpty())
                Text("Couldn't reach WildRiftFire: $syncError", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            CounterPanel(store, champs, enemies, compact = false, onScan = onScan, scanStatus = scanStatus, onOpen = onOpen)
            Text(SOURCE_NOTE, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    @Composable
    private fun Hero(on: Boolean, onClick: () -> Unit) {
        val cs = MaterialTheme.colorScheme
        val dot by animateColorAsState(if (on) cs.primary else cs.outline, tween(200), label = "dot")
        Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
            Column(
                Modifier.background(Brush.verticalGradient(listOf(cs.primary.copy(alpha = 0.10f), Color.Transparent))).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
                    Spacer(Modifier.width(8.dp))
                    Text(if (on) "Bubble is on" else "Bubble is off", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                }
                Text(
                    if (on) "Tap the floating mark in champion select." else "Counter picks over your game.",
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
                )
                Button(onClick, Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(16.dp)) {
                    Icon(if (on) Icons.Outlined.Stop else Icons.Outlined.PlayArrow, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (on) "Stop bubble" else "Start bubble", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }

    // ---------- Patch ----------

    @Composable
    private fun PatchTab(posts: List<PatchPost>, syncedAt: Long, syncing: Boolean, error: String, onSync: () -> Unit, open: (String) -> Unit) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(posts.firstOrNull()?.title?.substringAfterLast("Patch Notes ")?.let { "Patch $it" } ?: "Patch", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            when {
                                syncedAt == 0L -> "Not synced yet"
                                System.currentTimeMillis() - syncedAt < 60_000 -> "Updated just now"
                                else -> "Updated ${DateUtils.getRelativeTimeSpanString(syncedAt)}"
                            },
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (syncing) CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), strokeWidth = 2.dp)
                    else IconButton(onSync) { Icon(Icons.Outlined.Refresh, "Refresh data") }
                }
            }
            if (error.isNotEmpty()) item { Text("Refresh failed: $error", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            item {
                Text(
                    "Official patch notes from wildrift.leagueoflegends.com. Champion pages show each champion's latest build and counters from WildRiftFire.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            if (posts.isEmpty() && !syncing) item { Empty(Icons.AutoMirrored.Outlined.Article, "Tap refresh to load the latest patch notes.") }
            items(posts, key = { it.url }) { p ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { open(p.url) }.heightIn(min = 56.dp).padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(p.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(p.date.take(10), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Outlined.OpenInNew, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    // ---------- Items ----------

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun ItemsTab(items: List<Item>) {
        var q by rememberSaveable { mutableStateOf("") }
        var tag by rememberSaveable { mutableStateOf("All") }
        val tags = remember(items) { listOf("All") + items.flatMap { it.tags }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key } }
        val shown = remember(items, q, tag) { items.filter { (tag == "All" || tag in it.tags) && it.name.contains(q.trim(), ignoreCase = true) } }
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            OutlinedTextField(
                q, { q = it }, Modifier.fillMaxWidth().padding(top = 12.dp),
                placeholder = { Text("Search ${items.size} items") }, singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, null) }, shape = RoundedCornerShape(16.dp),
                trailingIcon = { if (q.isNotEmpty()) IconButton({ q = "" }) { Icon(Icons.Outlined.Close, "Clear search") } },
            )
            LazyRow(
                Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(tags, key = { it }) { t -> FilterChip(tag == t, { tag = t }, { Text(t) }) }
            }
            if (items.isEmpty()) Empty(Icons.Outlined.Shield, "Loading items from WildRiftFire…")
            LazyVerticalGrid(
                GridCells.Adaptive(76.dp), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(shown, key = { it.name }) { it ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ChampIcon(it.icon, 56.dp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            it.name, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Text(it.tags.joinToString(" · "), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.primary, maxLines = 1)
                    }
                }
            }
        }
    }

    // ---------- Champions ----------

    @Composable
    private fun ChampionsTab(champs: List<Champ>, onOpen: (Champ) -> Unit) {
        var q by rememberSaveable { mutableStateOf("") }
        val shown = remember(q, champs) { champs.filter { it.name.contains(q.trim(), ignoreCase = true) } }
        var cols by remember { mutableIntStateOf(store.gridCols) }
        val small = cols >= 5
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    q, { q = it }, Modifier.weight(1f),
                    placeholder = { Text("Search ${champs.size} champions") }, singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, null) }, shape = RoundedCornerShape(16.dp),
                    trailingIcon = { if (q.isNotEmpty()) IconButton({ q = "" }) { Icon(Icons.Outlined.Close, "Clear search") } },
                )
                Spacer(Modifier.width(8.dp))
                // Cycles 3 → 4 → 5 → 3 per row.
                FilledTonalIconButton({ cols = if (cols >= 5) 3 else cols + 1; store.gridCols = cols }, Modifier.size(52.dp)) {
                    Icon(
                        when (cols) { 3 -> Icons.Outlined.GridView; 4 -> Icons.Outlined.Apps; else -> Icons.Outlined.ViewComfy },
                        "Champion size: $cols per row",
                    )
                }
            }
            if (champs.isEmpty()) Empty(Icons.Outlined.GridView, "Loading champions from WildRiftFire…")
            LazyVerticalGrid(
                GridCells.Fixed(cols), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(if (small) 8.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (small) 10.dp else 14.dp),
            ) {
                items(shown, key = { it.slug }) { c ->
                    Column(
                        Modifier.clip(RoundedCornerShape(14.dp)).clickable { onOpen(c) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AsyncImage(
                            c.icon, null,
                            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(if (small) 10.dp else 14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            c.name, style = if (small) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    // ---------- Settings ----------

    @Composable
    private fun SettingsSheet(theme: ThemeState, setTheme: (ThemeState) -> Unit) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 32.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text("Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)

            Section("Appearance") {
                @OptIn(ExperimentalMaterial3Api::class)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("System", "Light", "Dark").forEachIndexed { i, label ->
                        SegmentedButton(theme.mode == i, { setTheme(theme.copy(mode = i)) }, SegmentedButtonDefaults.itemShape(i, 3), icon = {}) { Text(label) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    (Palettes.indices + WALLPAPER).forEach { i ->
                        val dark = isDark(theme)
                        val c = if (i == WALLPAPER) null else Palettes[i].let { if (dark) it.dark else it.light }
                        Swatch(c, if (i == WALLPAPER) "Auto" else Palettes[i].name, theme.palette == i) { setTheme(theme.copy(palette = i)) }
                    }
                }
                Spacer(Modifier.height(4.dp))
                SwitchRow("AMOLED black", "Pure black backgrounds in dark mode", theme.amoled) { setTheme(theme.copy(amoled = it)) }
            }

            Section("Data source") {
                Text(SOURCE_NOTE, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Patch notes come from wildrift.leagueoflegends.com. All game names and art belong to Riot Games.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton({ startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(WildRiftFire.SITE))) }, contentPadding = PaddingValues(0.dp)) {
                    Text("Visit WildRiftFire.com")
                }
            }

            Text("RIFT 1.6 · Made by Eslam Elaraby", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    @Composable
    private fun Swatch(color: Color?, name: String, selected: Boolean, onClick: () -> Unit) {
        val cs = MaterialTheme.colorScheme
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(44.dp)) {
            Box(
                Modifier.size(44.dp).clip(CircleShape)
                    .border(2.dp, if (selected) cs.onSurface else Color.Transparent, CircleShape)
                    .padding(4.dp).clip(CircleShape)
                    .background(color?.let { Brush.linearGradient(listOf(it, it)) } ?: Brush.sweepGradient(listOf(Color(0xFFF87171), Color(0xFFFBBF24), Color(0xFF34D399), Color(0xFF60A5FA), Color(0xFFA78BFA), Color(0xFFF87171))))
                    .clickable(role = Role.RadioButton, onClick = onClick)
                    .semantics { contentDescription = "$name theme" + if (selected) ", selected" else "" },
                contentAlignment = Alignment.Center,
            ) { if (selected) Icon(Icons.Outlined.Check, null, Modifier.size(18.dp), tint = if (color == null) Color.White else cs.onPrimary) }
            Text(name, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Clip)
        }
    }

    // ---------- Pieces ----------

    @Composable
    private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) = Column {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 10.dp))
        content()
    }

    @Composable
    private fun SwitchRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) = Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Switch) { onChange(!checked) }
            .heightIn(min = 56.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked, null)
    }

    @Composable
    private fun Empty(icon: ImageVector, text: String) = Column(
        Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
