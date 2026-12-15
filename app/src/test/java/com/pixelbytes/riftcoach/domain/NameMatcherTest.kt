package com.pixelbytes.riftcoach.domain

import com.pixelbytes.riftcoach.data.model.Champion
import org.junit.Assert.assertEquals
import org.junit.Test

class NameMatcherTest {
    private val champions = listOf("Ahri", "Aurelion Sol", "Dr. Mundo", "Lux", "Garen", "Kai'Sa", "Vi")
        .map { Champion(it, it.lowercase().filter(Char::isLetter), "", emptyList()) }

    @Test
    fun matchesNamesAndSplitsTeamsBySide() {
        val r = NameMatcher.match(
            listOf(
                SeenText("Garen", 0.1f), SeenText("Player123 Lux", 0.2f), SeenText("Vi", 0.15f), // my team, left
                SeenText("Ahrl", 0.8f), SeenText("Aurelion Sol", 0.85f), // "Ahrl": OCR slip on Ahri
                SeenText("Dr. Mundo", 0.9f), SeenText("KaiSa", 0.9f), SeenText("BAN", 0.9f),
            ),
            champions,
        )
        assertEquals(listOf("ahri", "aurelionsol", "drmundo", "kaisa"), r.enemies)
        assertEquals(listOf("garen", "lux", "vi"), r.allies)
    }

    @Test
    fun shortWordsDontFuzzyMatch() {
        // "Lix" is one letter off "Lux" but 3-letter names only match exactly.
        assertEquals(emptyList<String>(), NameMatcher.match(listOf(SeenText("Lix", 0.9f)), champions).enemies)
    }
}
