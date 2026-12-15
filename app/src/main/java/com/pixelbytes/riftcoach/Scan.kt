package com.pixelbytes.riftcoach

import android.graphics.Bitmap
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

fun scanSummary(s: ScanResult, champs: List<Champ>): String {
    val names = champs.associate { it.slug to it.name }
    fun list(slugs: List<String>) = slugs.joinToString(", ") { names[it] ?: it }
    return when {
        s.enemies.isNotEmpty() -> "Read enemies: ${list(s.enemies)}" + if (s.allies.isNotEmpty()) " · your team: ${list(s.allies)}" else ""
        s.allies.isNotEmpty() -> "Only found your team (${list(s.allies)}). Add the enemies by typing."
        else -> "No champion names found on that screen. Add the enemies by typing."
    }
}

/** A piece of text read from the screen and where its centre sits across the width (0 = left edge, 1 = right). */
data class Seen(val text: String, val x: Float)
data class ScanResult(val enemies: List<String>, val allies: List<String>)

/**
 * Reads champion names off a champion-select screenshot with on-device OCR (ML Kit, no key, no upload)
 * and matches them against the app's champion list. In Wild Rift's draft your team is on the left and
 * the enemy team on the right, so names right of centre are enemies.
 */
object Scan {
    private fun norm(s: String) = s.lowercase().filter { it.isLetter() }

    /** OCR slips: one wrong letter on 5+ letter names; on 4-letter names only the i/l/j look-alikes. */
    private fun closeEnough(name: String, read: String): Boolean {
        if (name.length != read.length || name.length < 4) return false
        val diffs = name.zip(read).filter { (a, b) -> a != b }
        if (diffs.size != 1) return false
        return name.length >= 5 || diffs.all { (a, b) -> a in "ilj" && b in "ilj" }
    }

    /** Pure matching step, kept separate from OCR so it can be unit tested. */
    fun match(seen: List<Seen>, champs: List<Champ>): ScanResult {
        val byNorm = champs.associateBy { norm(it.name) }.filterKeys { it.length >= 2 }
        val hits = linkedMapOf<String, Float>()
        for (s in seen) {
            // Try the whole line, every word, and every pair of words ("Aurelion Sol", "Dr. Mundo").
            val words = s.text.split(Regex("\\s+")).filter { it.isNotBlank() }
            val candidates = buildList {
                add(s.text); addAll(words)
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

    /** Blocking OCR call; run off the main thread. */
    fun read(bitmap: Bitmap, champs: List<Champ>): ScanResult {
        val text = Tasks.await(TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).process(InputImage.fromBitmap(bitmap, 0)))
        val w = bitmap.width.toFloat()
        val seen = text.textBlocks.flatMap { b -> b.lines }.map { l ->
            Seen(l.text, (l.boundingBox?.centerX() ?: 0) / w)
        }
        return match(seen, champs)
    }
}
