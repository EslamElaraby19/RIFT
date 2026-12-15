package com.pixelbytes.riftcoach.domain

import com.pixelbytes.riftcoach.data.model.Champion
import com.pixelbytes.riftcoach.data.remote.WildRiftFireParser
import org.junit.Assert.assertEquals
import org.junit.Test

class NameMatcherTest {
    private fun slug(name: String) = name.lowercase().filter(Char::isLetter)

    private val champions = listOf(
        "Ahri", "Aurelion Sol", "Dr. Mundo", "Lux", "Garen", "Kai'Sa", "Vi",
        "Tryndamere", "Yasuo", "Olaf", "Jinx", "Twisted Fate", "Zed", "Vayne", "Braum",
        "Annie", "Ashe", "Blitzcrank", "Master Yi", "Nasus", "Soraka", "Janna",
        "Amumu", "Fiora", "Alistar", "Nunu & Willump", "Heimerdinger", "Rammus", "Leona", "Sona",
    ).map { Champion(it, slug(it), "", emptyList()) }

    // --- OCR-line builders using the geometry of 16:9 Wild Rift screens ---

    /** Ally column: champion name with the player name directly below, both starting at the same left edge. */
    private fun leftTitle(text: String, top: Float, player: String, left: Float = 0.156f): List<SeenText> {
        val titleWidth = (text.length * 0.012f).coerceIn(0.03f, 0.14f)
        val title = SeenText(text, left, top, left + titleWidth, top + 0.024f)
        val playerWidth = (player.length * 0.009f).coerceIn(0.03f, 0.08f)
        val subtitle = SeenText(player, left, title.bottom + 0.017f, left + playerWidth, title.bottom + 0.035f)
        return listOf(title, subtitle)
    }

    /** Enemy column: champion name with the player name below, both ending at the same right edge. */
    private fun rightTitle(text: String, top: Float, player: String, right: Float = 0.88f): List<SeenText> {
        val titleWidth = (text.length * 0.011f).coerceIn(0.03f, 0.115f)
        val title = SeenText(text, right - titleWidth, top, right, top + 0.024f)
        val playerWidth = (player.length * 0.009f).coerceIn(0.03f, 0.072f)
        val subtitle = SeenText(player, right - playerWidth, title.bottom + 0.017f, right, title.bottom + 0.035f)
        return listOf(title, subtitle)
    }

    /** The central champion pool: names under three rows of five portraits, right in the middle of the screen. */
    private fun poolGrid(): List<SeenText> {
        val columns = listOf(0.352f, 0.437f, 0.508f, 0.583f, 0.654f)
        val rows = listOf(
            listOf("Ahri", "Annie", "Ashe", "Aurelion Sol", "Blitzcrank"),
            listOf("Garen", "Jinx", "Lux", "Master Yi", "Nasus"),
            listOf("Soraka", "Vi", "Janna"),
        )
        val rowY = listOf(0.338f, 0.480f, 0.620f)
        return rows.flatMapIndexed { r, names ->
            names.mapIndexed { c, name -> SeenText(name, columns[c] - 0.03f, rowY[r] - 0.011f, columns[c] + 0.03f, rowY[r] + 0.011f) }
        }
    }

    /** Loading screen card: skin/caption line with the player name right under it, centred on the card. */
    private fun cardCaption(text: String, player: String, cx: Float, cy: Float, width: Float = 0.10f): List<SeenText> {
        val caption = SeenText(text, cx - width / 2, cy - 0.010f, cx + width / 2, cy + 0.010f)
        val subtitle = SeenText(player, cx - 0.03f, caption.bottom + 0.008f, cx + 0.03f, caption.bottom + 0.024f)
        return listOf(caption, subtitle)
    }

    private val draftRowTops = listOf(0.208f, 0.303f, 0.398f, 0.493f, 0.588f)

    private fun enemySolo(text: String): List<String> =
        NameMatcher.match(rightTitle(text, 0.208f, "Player 1"), champions).enemies

    @Test
    fun draftScreenReadsSideColumnsAndIgnoresChampionPool() {
        val seen = buildList {
            addAll(leftTitle("Zed", draftRowTops[0], "Ahri")) // champion-like player name must not count
            addAll(leftTitle("Vayne", draftRowTops[1], "Jerrrrrrrr"))
            addAll(leftTitle("Garen", draftRowTops[2], "xRabbit"))
            addAll(leftTitle("Braum", draftRowTops[3], "pdd"))
            addAll(leftTitle("SELECTING...", draftRowTops[4], "Me"))
            add(SeenText("SELECT YOUR CHAMPION!", 0.41f, 0.095f, 0.59f, 0.115f))
            addAll(poolGrid())
            add(SeenText("LOCK IN", 0.46f, 0.85f, 0.54f, 0.88f))
            addAll(rightTitle("Tryndamere", draftRowTops[0], "Player 1"))
            addAll(rightTitle("Yasuo", draftRowTops[1], "Player 2"))
            addAll(rightTitle("Olaf", draftRowTops[2], "Lux")) // player name is also a pool champion
            addAll(rightTitle("Jinx", draftRowTops[3], "Player 4"))
            addAll(rightTitle("Twisted Fate", draftRowTops[4], "Player 5"))
        }
        val r = NameMatcher.match(seen, champions)
        assertEquals(listOf("tryndamere", "yasuo", "olaf", "jinx", "twistedfate"), r.enemies)
        assertEquals(listOf("zed", "vayne", "garen", "braum"), r.allies)
    }

    @Test
    fun pickScreenWithPoolButNoPicksYetFindsNothing() {
        val seen = buildList {
            for (i in 0 until 5) {
                val side = if (i % 2 == 0) "SELECTING..." else "SUGGESTING..."
                addAll(leftTitle(side, draftRowTops[i], "Ally $i"))
                addAll(rightTitle(side, draftRowTops[i], "Player ${i + 1}"))
            }
            addAll(poolGrid())
        }
        val r = NameMatcher.match(seen, champions)
        assertEquals(emptyList<String>(), r.enemies)
        assertEquals(emptyList<String>(), r.allies)
    }

    @Test
    fun chatWithChampionNameAtTheBottomIsNotAnEnemyNorALoadingScreen() {
        val seen = buildList {
            addAll(leftTitle("Zed", draftRowTops[0], "Yuke"))
            addAll(leftTitle("Vayne", draftRowTops[1], "Jerrrrrrrr"))
            for (i in 2 until 5) addAll(rightTitle("SELECTING...", draftRowTops[i], "Player ${i + 1}"))
            addAll(poolGrid())
            add(SeenText("ban yasuo", 0.05f, 0.90f, 0.15f, 0.92f))
        }
        val r = NameMatcher.match(seen, champions)
        assertEquals(emptyList<String>(), r.enemies)
        assertEquals(listOf("zed", "vayne"), r.allies)
    }

    @Test
    fun preparationRowOfAllyNamesIsNotTakenForEnemies() {
        val xs = listOf(0.22f, 0.37f, 0.52f, 0.67f, 0.82f)
        val names = listOf("Zed", "Vayne", "Garen", "Ahri", "Lux")
        val seen = names.mapIndexed { i, n -> SeenText(n, xs[i] - 0.03f, 0.69f, xs[i] + 0.03f, 0.71f) }
        val r = NameMatcher.match(seen, champions)
        assertEquals(emptyList<String>(), r.enemies)
        assertEquals(emptyList<String>(), r.allies)
    }

    @Test
    fun loadingScreenReadsTopRowAsAlliesAndBottomRowAsEnemies() {
        val xs = listOf(0.185f, 0.36f, 0.52f, 0.68f, 0.84f)
        val allies = listOf(
            "Crime City Jinx" to "Noob Yasuo",
            "Amumu" to "Player 1 (AI)",
            "Zed" to "Player 2 (AI)",
            "Fiora" to "Player 3 (AI)",
            "Braum" to "Player 4 (AI)",
        )
        val enemies = listOf(
            "Marauder Ashe" to "Player 5 (AI)",
            "Olaf" to "Player 6 (AI)",
            "Annie" to "Player 7 (AI)",
            "Tryndamere" to "Player 8 (AI)",
            "Alistar" to "Player 9 (AI)",
        )
        val seen = buildList {
            allies.forEachIndexed { i, (caption, player) -> addAll(cardCaption(caption, player, xs[i], 0.335f)) }
            add(
                SeenText(
                    "Jinx can alternate between Pow-pow and Fishbones, trading Attack Speed for Range and AOE damage.",
                    0.25f, 0.49f, 0.75f, 0.51f,
                ),
            )
            enemies.forEachIndexed { i, (caption, player) -> addAll(cardCaption(caption, player, xs[i], 0.80f)) }
        }
        val r = NameMatcher.match(seen, champions)
        assertEquals(listOf("ashe", "olaf", "annie", "tryndamere", "alistar"), r.enemies)
        assertEquals(listOf("jinx", "amumu", "zed", "fiora", "braum"), r.allies)
    }

    @Test
    fun loadingScreenTopRowAllyWithoutReadableEnemyRowIsNeverAnEnemy() {
        // Only the top row was read; the bottom (enemy) row produced no text.
        val seen = buildList {
            addAll(cardCaption("Amumu", "Player 1", 0.185f, 0.335f))
            addAll(cardCaption("Zed", "Player 2", 0.36f, 0.335f))
            addAll(cardCaption("Jinx", "Player 3", 0.84f, 0.335f)) // right-most ally of the top row
        }
        val r = NameMatcher.match(seen, champions)
        assertEquals(emptyList<String>(), r.enemies)
        assertEquals(listOf("amumu", "zed", "jinx"), r.allies)
    }

    @Test
    fun loadingScreenHandlesLongSkinNamesAndMultiWordChampions() {
        val seen = buildList {
            addAll(cardCaption("Amumu", "Player 1", 0.18f, 0.335f))
            addAll(cardCaption("Zed", "Player 2", 0.84f, 0.335f))
            addAll(cardCaption("Workshop Nunu & Willump", "Player 3", 0.20f, 0.80f, width = 0.14f))
            addAll(cardCaption("K/DA ALL OUT Kai'Sa", "Player 4", 0.50f, 0.80f, width = 0.14f))
            addAll(cardCaption("Guardian of the Sands Rammus", "Player 5", 0.80f, 0.80f, width = 0.16f))
        }
        val r = NameMatcher.match(seen, champions)
        assertEquals(listOf("nunuwillump", "kaisa", "rammus"), r.enemies)
        assertEquals(listOf("amumu", "zed"), r.allies)
    }

    @Test
    fun ocrLookAlikesAndOneLetterSlipsMatch() {
        assertEquals(listOf("ahri"), enemySolo("Ahrl")) // l read for i
        assertEquals(listOf("kaisa"), enemySolo("KAI5A")) // 5 read for s
        assertEquals(listOf("kaisa"), enemySolo("Kai Sa")) // apostrophe dropped, split in two
        assertEquals(listOf("nunuwillump"), enemySolo("Nunu and Willump"))
        assertEquals(listOf("nunuwillump"), enemySolo("Nunu & Willump"))
        assertEquals(listOf("nunuwillump"), enemySolo("Nunu Willump"))
        assertEquals(listOf("drmundo"), enemySolo("Dr Mundo"))
        assertEquals(listOf("drmundo"), enemySolo("Dr. Mundo"))
        assertEquals(listOf("tryndamere"), enemySolo("Tryndamerc")) // one slip on a long name
        assertEquals(listOf("tryndamere"), enemySolo("T R Y N D A M E R E")) // letter-spaced title
        assertEquals(listOf("heimerdinger"), enemySolo("Haimerdingor")) // two slips on a very long name
    }

    @Test
    fun shortOrStateWordsDoNotFuzzyMatch() {
        assertEquals(emptyList<String>(), enemySolo("Lix")) // one slip from Lux, but 3-letter names must be exact
        assertEquals(emptyList<String>(), enemySolo("SELECTING..."))
        assertEquals(emptyList<String>(), enemySolo("SUGGESTING..."))
        assertEquals(emptyList<String>(), enemySolo("NEXT..."))
    }

    @Test
    fun everyChampionInTheRosterMatchesItsOwnExactName() {
        val home = javaClass.classLoader!!.getResource("wrf_home.html")!!.readText()
        val roster = WildRiftFireParser.parseHome(home)
        for (champion in roster) {
            val r = NameMatcher.match(rightTitle(champion.name, 0.208f, "Player 1"), roster)
            assertEquals(champion.name, listOf(champion.slug), r.enemies)
            assertEquals(champion.name, emptyList<String>(), r.allies)
        }
    }
}
