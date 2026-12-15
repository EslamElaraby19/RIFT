package com.pixelbytes.riftcoach.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pixelbytes.riftcoach.R
import com.pixelbytes.riftcoach.ui.champions.ChampionSheet
import com.pixelbytes.riftcoach.ui.champions.ChampionsScreen
import com.pixelbytes.riftcoach.ui.coach.CoachScreen
import com.pixelbytes.riftcoach.ui.components.FloatingNav
import com.pixelbytes.riftcoach.ui.components.NavItem
import com.pixelbytes.riftcoach.ui.items.ItemsScreen
import com.pixelbytes.riftcoach.ui.patch.PatchScreen
import com.pixelbytes.riftcoach.ui.settings.SettingsSheet
import com.pixelbytes.riftcoach.ui.theme.Wordmark
import com.pixelbytes.riftcoach.ui.tiers.TiersScreen

/** Root composable: top bar, floating nav, the current tab and the sheets. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(vm: MainViewModel, onToggleBubble: () -> Unit, onScanImage: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.Coach) }
    var settingsOpen by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(0f to cs.primary.copy(alpha = 0.10f), 0.30f to cs.background, 1f to cs.background),
        ),
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = cs.onBackground,
            topBar = { TopBar { settingsOpen = true } },
            bottomBar = {
                FloatingNav(Tab.entries.map { NavItem(it, stringResource(it.label), it.icon) }, tab) { tab = it }
            },
        ) { pad ->
            AnimatedContent(
                tab,
                Modifier.padding(pad),
                // Fade-through: the old tab leaves fast, the new one settles in from 97%.
                transitionSpec = {
                    (fadeIn(tween(TAB_IN_MS, delayMillis = TAB_OUT_MS)) + scaleIn(tween(TAB_IN_MS, delayMillis = TAB_OUT_MS), TAB_SCALE))
                        .togetherWith(fadeOut(tween(TAB_OUT_MS)))
                },
                label = "tab",
            ) { t ->
                when (t) {
                    Tab.Coach -> CoachScreen(vm, onToggleBubble, onScanImage)
                    Tab.Tiers -> TiersScreen(vm)
                    Tab.Champions -> ChampionsScreen(vm)
                    Tab.Items -> ItemsScreen(vm)
                    Tab.Patch -> PatchScreen(vm)
                }
            }
        }
    }

    if (settingsOpen) {
        ModalBottomSheet({ settingsOpen = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            SettingsSheet(vm.theme, vm::updateTheme)
        }
    }
    vm.detail?.let { detail ->
        ModalBottomSheet(vm::closeChampion, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Box(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
                ChampionSheet(detail, vm.data.champions, vm::openChampion)
            }
        }
    }
}

@Composable
private fun TopBar(onSettings: () -> Unit) = Row(
    Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Icon(painterResource(R.drawable.ic_rift), null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.width(10.dp))
    Text(stringResource(R.string.app_name), style = Wordmark, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onBackground)
    FilledTonalIconButton(onSettings, Modifier.size(42.dp)) {
        Icon(Icons.Outlined.Settings, stringResource(R.string.settings), Modifier.size(21.dp))
    }
}

private const val TAB_IN_MS = 210
private const val TAB_OUT_MS = 90
private const val TAB_SCALE = 0.97f
