package com.pixelbytes.riftcoach.domain

import com.pixelbytes.riftcoach.data.model.Champion
import kotlin.math.min

/**
 * Matches OCR lines to champion names using where each line sits on screen.
 *
 * Wild Rift's draft screen shows your team in a column on the left and the opponents in a column on the
 * right. The champion pool in the middle prints champion names under its portraits too, so only names
 * inside the two side columns count. On the loading screen the teams are two rows of cards, your team on
 * top and the opponents at the bottom, and each card may print a skin name ending with the champion's
 * name ("Marauder Ashe").
 */
object NameMatcher {
    // Draft screen, measured on 16:9–20:9 gameplay captures: side columns sit near the edges, the pool is centred.
    private const val ALLY_MAX_X = 0.30f
    private const val ENEMY_MIN_X = 0.72f
    private const val DRAFT_MAX_Y = 0.66f // 5th pick row ends around 0.62; bottom controls/chat start lower

    // Loading screen: top row of cards (allies) and bottom row of cards (opponents).
    private const val ROW_TOP_MAX_Y = 0.55f
    private const val ROW_BOTTOM_MIN_Y = 0.68f
    private const val ROW_MAX_Y_SPREAD = 0.12f // cards of one row share a baseline; draft rows are ~0.1 apart
    private const val LOADING_MIN_TOP = 2
    private const val LOADING_TOP_SPREAD = 0.40f
    private const val LOADING_BOTTOM_SPREAD = 0.30f
    private const val LOADING_BOTTOM_FULL_SPREAD = 0.40f

    // A caption is a short on-screen label, not a sentence (chat, loading tips, "SELECT YOUR CHAMPION!").
    private const val MAX_CAPTION_WIDTH = 0.40f
    private const val MAX_CAPTION_WORDS = 7

    // A player name is set right under the team's champion name, much closer than the next row's title.
    private const val SUBTITLE_MAX_GAP = 0.030f
    private const val VERTICAL_OVERLAP = 0.010f
    private const val ALIGN_OVERLAP = 0.40f

    fun match(seen: List<SeenText>, champions: List<Champion>): ScanResult {
        if (champions.isEmpty()) return ScanResult(emptyList(), emptyList())
        val matcher = ChampionMatcher(champions)
        val captions = seen.filter(::isCaption)
        val titles = captions.filterNot { line -> isSubtitle(line, captions) }

        val captionMatches = titles.mapNotNull { line -> matcher.matchCaption(line.text)?.let { Found(it, line) } }
        val topRow = captionMatches.filter { it.line.centerY < ROW_TOP_MAX_Y }
        val bottomRow = captionMatches.filter { it.line.centerY >= ROW_BOTTOM_MIN_Y }
        val topIsRow = topRow.size >= LOADING_MIN_TOP && spreadX(topRow) >= LOADING_TOP_SPREAD && spreadY(topRow) <= ROW_MAX_Y_SPREAD
        val bottomIsRow = bottomRow.isNotEmpty() && spreadX(bottomRow) >= LOADING_BOTTOM_SPREAD && spreadY(bottomRow) <= ROW_MAX_Y_SPREAD
        // Loading screen: the top row is your team; the bottom row, when readable, is the enemy.
        // Also when the bottom row wasn't read, a clear top row must not fall through to the draft columns
        // (the top-right ally would otherwise look like an enemy-column pick).
        if (topIsRow || (bottomIsRow && topRow.isNotEmpty() && spreadX(bottomRow) >= LOADING_BOTTOM_FULL_SPREAD)) {
            return ScanResult(
                enemies = if (bottomIsRow) slugsInOrder(bottomRow, byX = true) else emptyList(),
                allies = slugsInOrder(topRow, byX = true),
            )
        }

        // Draft screen: only the two side columns, and only above the bottom controls/chat area.
        val columns = titles.mapNotNull { line ->
            if (line.centerY > DRAFT_MAX_Y) return@mapNotNull null
            if (line.centerX in ALLY_MAX_X..ENEMY_MIN_X) return@mapNotNull null // champion pool in the middle
            matcher.matchWholeLine(line.text)?.let { Found(it, line) }
        }
        val allyHits = columns.filter { it.line.centerX < ALLY_MAX_X }.sortedBy { it.line.centerY }
        val enemyHits = columns.filter { it.line.centerX > ENEMY_MIN_X }.sortedBy { it.line.centerY }
        val enemies = slugsInOrder(enemyHits, byX = false)
        val enemySet = enemies.toSet()
        return ScanResult(enemies = enemies, allies = slugsInOrder(allyHits, byX = false).filter { it !in enemySet })
    }

    private data class Found(val slug: String, val line: SeenText)

    private fun slugsInOrder(found: List<Found>, byX: Boolean): List<String> {
        val sorted = if (byX) {
            found.sortedWith(compareBy({ it.line.centerX }, { it.line.centerY }))
        } else {
            found.sortedBy { it.line.centerY }
        }
        return sorted.map { it.slug }.distinct()
    }

    private fun spreadX(found: List<Found>) = found.maxOf { it.line.centerX } - found.minOf { it.line.centerX }

    private fun spreadY(found: List<Found>) = found.maxOf { it.line.centerY } - found.minOf { it.line.centerY }

    private fun isCaption(line: SeenText): Boolean {
        if (line.width <= 0f || line.width > MAX_CAPTION_WIDTH) return false
        val words = ChampionMatcher.wordCount(line.text)
        return words in 1..MAX_CAPTION_WORDS
    }

    /**
     * True when [line] is a smaller player-name label sitting right under another line that overlaps it
     * horizontally. Only the top line of each slot can be a champion name.
     */
    private fun isSubtitle(line: SeenText, all: List<SeenText>): Boolean {
        var gapAbove = Float.MAX_VALUE
        var gapBelow = Float.MAX_VALUE
        for (other in all) {
            if (other === line || !alignedHorizontally(line, other)) continue
            if (other.centerY < line.centerY) {
                val gap = line.top - other.bottom
                if (gap >= -VERTICAL_OVERLAP) gapAbove = min(gapAbove, gap)
            } else if (other.centerY > line.centerY) {
                val gap = other.top - line.bottom
                if (gap >= -VERTICAL_OVERLAP) gapBelow = min(gapBelow, gap)
            }
        }
        return gapAbove <= SUBTITLE_MAX_GAP && gapAbove < gapBelow
    }

    private fun alignedHorizontally(a: SeenText, b: SeenText): Boolean {
        val overlap = min(a.right, b.right) - maxOf(a.left, b.left)
        val narrower = min(a.width, b.width)
        return narrower > 0f && overlap >= ALIGN_OVERLAP * narrower
    }
}
