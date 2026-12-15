package com.pixelbytes.riftcoach.data.remote

import com.pixelbytes.riftcoach.data.model.Lane
import com.pixelbytes.riftcoach.data.model.RoleStat
import com.pixelbytes.riftcoach.data.model.TierEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Runs against real pages saved from wildriftfire.com on 2026-12-14 (patch 7.3h) in src/test/resources. */
class WildRiftFireParserTest {
    private fun fixture(name: String) = javaClass.classLoader!!.getResource(name).readText()

    @Test
    fun homeListsEveryChampionWithLaneStats() {
        val champs = WildRiftFireParser.parseHome(fixture("wrf_home.html"))
        assertTrue("only ${champs.size}", champs.size > 140)
        val aatrox = champs.first { it.slug == "aatrox" }
        assertEquals("Aatrox", aatrox.name)
        assertEquals(RoleStat(Lane.Baron, 50.7, 7.2, 9.9), aatrox.roles.first())
        assertEquals(listOf(Lane.Baron, Lane.Jungle), aatrox.roles.map { it.lane })
        assertTrue(champs.any { it.name == "Cho'Gath" })
        assertTrue(champs.all { it.icon.startsWith("https://") })
    }

    @Test
    fun guideHasCountersBuildAndSkills() {
        val g = WildRiftFireParser.parseGuide("ahri", fixture("wrf_ahri.html"))
        assertEquals(listOf("Annie", "Syndra", "Aurelion Sol"), g.counters.map { it.name })
        assertEquals(Lane.Mid, g.counters.first().lane)
        assertEquals(listOf("Ornn", "Vi", "Thresh"), g.synergies.map { it.name })
        assertEquals(listOf(Lane.Baron, Lane.Jungle, Lane.Support), g.synergies.map { it.lane })
        assertEquals("S · Mid Lane", g.tier)
        assertEquals(listOf("Orb of Deception", "Fox-Fire", "Charm"), g.skills)

        val build = g.build.associate { it.heading to it.entries.map { e -> e.name } }
        assertEquals(listOf("Amplifying Tome"), build["Starting Item"])
        assertEquals(listOf("Luden's Echo", "Lich Bane", "Rabadon's Deathcap"), build["Core Items"])
        assertEquals(listOf("Flash", "Ignite"), build["Summoner Spells"])
        assertEquals("Electrocute", build["Runes"]?.first())
        assertEquals(listOf("Void Staff", "Oceanid's Trident"), build["vs Shielding"])
        assertEquals("https://www.wildriftfire.com/images/items/ludens-echo.png", g.build.first { it.heading == "Core Items" }.entries.first().icon)
        assertEquals("https://www.wildriftfire.com/images/runes/electrocute.png", g.build.first { it.heading == "Runes" }.entries.first().icon)

        assertEquals(listOf("Orb of Deception", "Fox-Fire", "Charm", "Spirit Rush"), g.skillRows.map { it.name })
        assertEquals(listOf(1, 4, 6, 7), g.skillRows.first().levels.take(4))
        assertTrue(g.skillRows.first().icon.startsWith("https://www.mobafire.com/images/ability/"))
    }

    @Test
    fun itemListHasIconsAndTags() {
        val items = WildRiftFireParser.parseItems(fixture("wrf_items.html"))
        assertTrue("only ${items.size}", items.size > 100)
        val luden = items.first { it.name == "Luden's Echo" }
        assertEquals(listOf("Magic"), luden.tags)
        assertEquals("https://www.wildriftfire.com/images/items/ludens-echo.png", luden.icon)
    }

    @Test
    fun tierListHasTiersLanesAndDeltas() {
        val t = WildRiftFireParser.parseTiers(fixture("wrf_tiers.html"))
        assertTrue("only ${t.size}", t.size > 50)
        assertEquals(listOf("S+", "S", "A", "B", "C"), t.map { it.tier }.distinct())
        assertEquals(TierEntry("S+", "mordekaiser", "Mordekaiser", Lane.Baron, "https://www.wildriftfire.com/images/runes/conqueror.png", 0), t.first())
        val ezreal = t.first { it.slug == "ezreal" }
        assertEquals(1, ezreal.delta)
        assertEquals(Lane.Dragon, ezreal.lane)
        assertTrue(t.mapNotNull { it.lane }.toSet().containsAll(Lane.entries))
    }
}
