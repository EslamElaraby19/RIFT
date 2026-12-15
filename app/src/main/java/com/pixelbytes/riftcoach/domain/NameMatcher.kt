package com.pixelbytes.riftcoach.domain

import com.pixelbytes.riftcoach.data.model.Champion

/** A line of text read from the screen and where its centre sits across the width (0 = left edge, 1 = right). */
data class SeenText(val text: String, val x: Float)

/** Champion slugs found on a champion-select screen, split by side. */
data class ScanResult(val enemies: List<String>, val allies: List<String>)

/**
 * Matches OCR text against the champion list. In Wild Rift's draft your team is on the left and
 * the enemy team on the right, so names right of centre are enemies.
 */
object NameMatcher {
    fun match(seen: List<SeenText>, champions: List<Champion>): ScanResult {
        val byNorm = champions.associateBy { norm(it.name) }.filterKeys { it.length >= 2 }
        val hits = linkedMapOf<String, Float>()
        for (s in seen) {
            // Try the whole line, each word and each pair of words ("Aurelion Sol", "Dr. Mundo").
            val words = s.text.split(Regex("\\s+")).filter { it.isNotBlank() }
            val candidates = buildList {
                add(s.text)
                addAll(words)
                words.zipWithNext { a, b -> add("$a $b") }
            }
            for (c in candidates) {
                val n = norm(c)
                if (n.length < 2) continue // "Vi" is the shortest name
                val champ = byNorm[n] ?: byNorm.entries.firstOrNull { (k, _) -> closeEnough(k, n) }?.value
                if (champ != null && champ.slug !in hits) hits[champ.slug] = s.x
            }
        }
        val (enemies, allies) = hits.entries.partition { it.value > 0.5f }
        return ScanResult(enemies.map { it.key }, allies.map { it.key })
    }

    private fun norm(s: String) = s.lowercase().filter { it.isLetter() }

    /** OCR slips: one wrong letter on names of 5+ letters; on 4-letter names only the i/l/j look-alikes. */
    private fun closeEnough(name: String, read: String): Boolean {
        if (name.length != read.length || name.length < 4) return false
        val diffs = name.zip(read).filter { (a, b) -> a != b }
        if (diffs.size != 1) return false
        return name.length >= 5 || diffs.all { (a, b) -> a in "ilj" && b in "ilj" }
    }
}
