package com.pixelbytes.riftcoach

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Real pages saved from wildriftfire.com on 2026-12-14 (patch 7.3h).
class WildRiftFireTest {
    private fun fixture(name: String) = javaClass.classLoader!!.getResource(name).readText()

    @Test fun homeListsEveryChampionWithLaneStats() {
        val champs = WildRiftFire.parseHome(fixture("wrf_home.html"))
        assertTrue("only ${champs.size}", champs.size > 140)
        val aatrox = champs.first { it.slug == "aatrox" }
        assertEquals("Aatrox", aatrox.name)
        assertEquals(RoleStat("Baron", 50.7, 7.2, 9.9), aatrox.roles.first())
        assertEquals(listOf("Baron", "Jungle"), aatrox.roles.map { it.lane })
        assertTrue(champs.any { it.name == "Cho'Gath" })
        assertTrue(champs.all { it.icon.startsWith("https://") })
    }

    @Test fun guideHasCountersBuildAndSkills() {
        val g = WildRiftFire.parseGuide("ahri", fixture("wrf_ahri.html"))
        assertEquals(listOf("Annie", "Syndra", "Aurelion Sol"), g.counters.map { it.name })
        assertEquals("Mid", g.counters.first().lane)
        assertEquals(listOf("Ornn", "Vi", "Thresh"), g.synergies.map { it.name })
        assertEquals(listOf("Baron", "Jungle", "Support"), g.synergies.map { it.lane })
        assertEquals("S · Mid Lane", g.tier)
        assertEquals(listOf("Orb of Deception", "Fox-Fire", "Charm"), g.skills)
        val heads = g.build.associate { it.heading to it.names }
        assertEquals(listOf("Amplifying Tome"), heads["Starting Item"])
        assertEquals(listOf("Luden's Echo", "Lich Bane", "Rabadon's Deathcap"), heads["Core Items"])
        assertEquals(listOf("Flash", "Ignite"), heads["Summoner Spells"])
        assertEquals("Electrocute", heads["Runes"]?.first())
        assertEquals(listOf("Void Staff", "Oceanid's Trident"), heads["vs Shielding"])
        assertEquals("https://www.wildriftfire.com/images/items/ludens-echo.png", g.build.first { it.heading == "Core Items" }.entries.first().icon)
        assertEquals("https://www.wildriftfire.com/images/runes/electrocute.png", g.build.first { it.heading == "Runes" }.entries.first().icon)
        assertEquals(listOf("Orb of Deception", "Fox-Fire", "Charm", "Spirit Rush"), g.skillRows.map { it.name })
        assertEquals(listOf(1, 4, 6, 7), g.skillRows.first().levels.take(4))
        assertTrue(g.skillRows.first().icon.startsWith("https://www.mobafire.com/images/ability/"))
    }

    @Test fun tierListHasTiersLanesAndDeltas() {
        val t = WildRiftFire.parseTiers(fixture("wrf_tiers.html"))
        assertTrue("only ${t.size}", t.size > 50)
        assertEquals(listOf("S+", "S", "A", "B", "C"), t.map { it.tier }.distinct())
        val morde = t.first()
        assertEquals(TierEntry("S+", "mordekaiser", "Mordekaiser", "Baron", "https://www.wildriftfire.com/images/runes/conqueror.png", 0), morde)
        assertEquals(1, t.first { it.slug == "ezreal" }.delta)
        assertEquals("Dragon", t.first { it.slug == "ezreal" }.lane)
        assertTrue(t.map { it.lane }.toSet().containsAll(LANES))
    }

    @Test fun itemListHasIconsAndTags() {
        val items = WildRiftFire.parseItems(fixture("wrf_items.html"))
        assertTrue("only ${items.size}", items.size > 100)
        val luden = items.first { it.name == "Luden's Echo" }
        assertEquals(listOf("Magic"), luden.tags)
        assertEquals("https://www.wildriftfire.com/images/items/ludens-echo.png", luden.icon)
    }

    @Test fun scanMatchesNamesAndSplitsTeamsBySide() {
        val champs = listOf("Ahri", "Aurelion Sol", "Dr. Mundo", "Lux", "Garen", "Kai'Sa", "Vi").map { Champ(it, it.lowercase().filter(Char::isLetter), "", emptyList()) }
        val r = Scan.match(
            listOf(
                Seen("Garen", 0.1f), Seen("Player123 Lux", 0.2f), Seen("Vi", 0.15f),          // my team, left
                Seen("Ahrl", 0.8f), Seen("Aurelion Sol", 0.85f),            // OCR slip on Ahri
                Seen("Dr. Mundo", 0.9f), Seen("KaiSa", 0.9f), Seen("BAN", 0.9f),
            ),
            champs,
        )
        assertEquals(listOf("ahri", "aurelionsol", "drmundo", "kaisa"), r.enemies)
        assertEquals(listOf("garen", "lux", "vi"), r.allies)
    }

    @Test fun suggestRanksSharedCountersInLaneFirst() {
        fun p(n: String, lane: String) = Pick(n, n.lowercase(), "", lane)
        val enemies = listOf(
            Guide("ahri", "", listOf(p("Annie", "Mid"), p("Syndra", "Mid"), p("Garen", "Baron")), emptyList(), emptyList(), emptyList()),
            Guide("zed", "", listOf(p("Syndra", "Mid"), p("Lux", "Mid")), emptyList(), emptyList(), emptyList()),
        )
        val champs = listOf(
            Champ("Ahri", "ahri", "", emptyList()), Champ("Zed", "zed", "", emptyList()),
            Champ("Annie", "annie", "", listOf(RoleStat("Mid", 49.0, 1.0, 1.0))),
            Champ("Lux", "lux", "", listOf(RoleStat("Mid", 52.0, 1.0, 1.0))),
        )
        val r = WildRiftFire.suggest(enemies, "Mid", champs)
        assertEquals(listOf("Syndra", "Lux", "Annie", "Garen"), r.map { it.first.name })
        assertEquals(listOf("Ahri", "Zed"), r.first().second)
    }
}
