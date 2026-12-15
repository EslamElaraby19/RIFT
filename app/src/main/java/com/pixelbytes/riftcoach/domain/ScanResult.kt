package com.pixelbytes.riftcoach.domain

/** Champion slugs found on a champion-select or loading screen, split by side and in on-screen order. */
data class ScanResult(val enemies: List<String>, val allies: List<String>)
