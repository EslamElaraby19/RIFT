package com.pixelbytes.riftcoach.domain

import com.pixelbytes.riftcoach.data.model.Champion
import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.min

/**
 * Normalizes OCR text and matches it against the champion names. Pure text logic; where the text sits on
 * screen is [NameMatcher]'s job.
 */
internal class ChampionMatcher(champions: List<Champion>) {
    private data class Alias(val norm: String, val slug: String)

    private val aliases: List<Alias> = champions
        .flatMap { c -> nameForms(c.name).map { Alias(it, c.slug) } }
        .distinct()

    /** Matches a line that is exactly a champion name, as the team columns in draft show it. */
    fun matchWholeLine(text: String): String? {
        val candidate = norm(text)
        return if (candidate.length < MIN_NAME_LENGTH) null else best(listOf(candidate))
    }

    /**
     * Matches a caption: the whole line, or a leading/trailing run of up to [MAX_SPAN_TOKENS] words.
     * Loading screen cards print the skin name followed by the champion ("Marauder Ashe").
     */
    fun matchCaption(text: String): String? {
        val tokens = tokens(text)
        if (tokens.isEmpty()) return null
        val candidates = LinkedHashSet<String>()
        candidates += norm(tokens.joinToString(" "))
        for (len in 1..min(MAX_SPAN_TOKENS, tokens.size)) {
            candidates += norm(tokens.subList(0, len).joinToString(" "))
            candidates += norm(tokens.subList(tokens.size - len, tokens.size).joinToString(" "))
        }
        return best(candidates.filter { it.length >= MIN_NAME_LENGTH })
    }

    private fun best(candidates: Collection<String>): String? {
        var best: Hit? = null
        var tied = false
        for (c in candidates) {
            for (a in aliases) {
                val budget = maxEdits(a.norm.length)
                if (abs(a.norm.length - c.length) > budget) continue
                val d = distanceWithin(c, a.norm, budget) ?: continue
                val hit = Hit(a.slug, d, a.norm.length)
                val cmp = best?.let(hit::compareTo) ?: -1
                when {
                    cmp < 0 -> {
                        best = hit
                        tied = false
                    }
                    cmp == 0 && hit.slug != best?.slug -> tied = true
                }
            }
        }
        // Two champions equally close to a fuzzy read is a guess, not a match.
        return best?.takeUnless { tied && it.distance > 0 }?.slug
    }

    private data class Hit(val slug: String, val distance: Int, val length: Int) : Comparable<Hit> {
        override fun compareTo(other: Hit): Int = compareValuesBy(this, other, { it.distance }, { -it.length })
    }

    companion object {
        private const val MIN_NAME_LENGTH = 2 // "Vi" is the shortest name
        private const val FUZZY_NAME_MIN = 5 // below this only exact (canonical) matches
        private const val LONG_NAME_MIN = 9 // two OCR slips are tolerated on long names
        private const val MAX_SPAN_TOKENS = 3 // "Nunu & Willump", "K/DA ALL OUT Kai'Sa"
        private val WHITESPACE = Regex("\\s+")

        /** How many words a caption has, after joining runs of single letters ("A S H E" is one word). */
        fun wordCount(text: String): Int = tokens(text).size

        /**
         * Lowercase letters only, with accents dropped, "&" read as "and", and common OCR look-alikes folded
         * together (l/I/1/| → i, 0 → o, 5 → s, 8 → b, 6/9 → g, 2 → z, 4 → a, 3 → e, 7 → t).
         */
        fun norm(s: String): String {
            val decomposed = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
            val out = StringBuilder(decomposed.length)
            for (ch in decomposed) {
                when (ch) {
                    '&' -> out.append("and")
                    '1', 'l', '|', '!' -> out.append('i')
                    '0' -> out.append('o')
                    '5' -> out.append('s')
                    '8' -> out.append('b')
                    '6', '9' -> out.append('g')
                    '2' -> out.append('z')
                    '4' -> out.append('a')
                    '3' -> out.append('e')
                    '7' -> out.append('t')
                    else -> if (ch.isLetter()) out.append(ch) // drops spaces, punctuation and combining marks
                }
            }
            return out.toString()
        }

        private fun nameForms(name: String): List<String> = listOfNotNull(
            norm(name),
            if ('&' in name) norm(name.replace("&", " ")) else null,
        ).filter { it.length >= MIN_NAME_LENGTH }

        private fun tokens(text: String): List<String> {
            val raw = text.trim().split(WHITESPACE).filter { it.isNotEmpty() }
            if (raw.isEmpty()) return emptyList()
            val out = ArrayList<String>(raw.size)
            var i = 0
            while (i < raw.size) {
                val start = i
                val joined = StringBuilder()
                while (i < raw.size && letterCount(raw[i]) == 1) {
                    joined.append(raw[i].filter(Char::isLetter))
                    i++
                }
                if (i - start >= 2) {
                    out += joined.toString() // spaced-out letters, e.g. "A S H E"
                } else {
                    i = start
                    out += raw[i]
                    i++
                }
            }
            return out
        }

        private fun letterCount(token: String): Int = token.count(Char::isLetter)

        /** One wrong letter on names of 5+ letters; two on names of 9+; shorter names must match exactly. */
        private fun maxEdits(nameLength: Int): Int = when {
            nameLength >= LONG_NAME_MIN -> 2
            nameLength >= FUZZY_NAME_MIN -> 1
            else -> 0
        }

        /** Optimal-string-alignment distance (counts a swapped pair as one slip), or null if over [max]. */
        private fun distanceWithin(a: String, b: String, max: Int): Int? {
            if (a == b) return 0
            if (max == 0) return null
            val n = a.length
            val m = b.length
            if (abs(n - m) > max) return null
            var prev2 = IntArray(m + 1)
            var prev = IntArray(m + 1) { it }
            var cur = IntArray(m + 1)
            for (i in 1..n) {
                cur[0] = i
                var rowMin = i
                for (j in 1..m) {
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    var v = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
                    if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                        v = minOf(v, prev2[j - 2] + 1)
                    }
                    cur[j] = v
                    if (v < rowMin) rowMin = v
                }
                if (rowMin > max) return null
                val tmp = prev2
                prev2 = prev
                prev = cur
                cur = tmp
            }
            val d = prev[m]
            return if (d <= max) d else null
        }
    }
}
