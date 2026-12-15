package com.pixelbytes.riftcoach.ui.tiers

import androidx.compose.runtime.Composable
import com.pixelbytes.riftcoach.ui.main.MainViewModel

/** The Tiers tab: the full-size tier list; tapping a champion opens their sheet. */
@Composable
fun TiersScreen(vm: MainViewModel) = TierList(vm.data.tiers, vm.data.champions, compact = false, onOpen = vm::openChampion)
