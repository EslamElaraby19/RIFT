package com.pixelbytes.riftcoach.data.local

import com.pixelbytes.riftcoach.data.model.Champion
import com.pixelbytes.riftcoach.data.model.Item
import com.pixelbytes.riftcoach.data.model.PatchPost
import com.pixelbytes.riftcoach.data.model.TierEntry
import java.io.File

/**
 * Files in the app's private dir: one JSON file per list, plus raw guide HTML in guides/.
 * A corrupt or missing file reads as empty; the next sync rewrites it.
 */
class DiskCache(private val dir: File) {
    var champions: List<Champion>
        get() = read("wrf_champions.json", JsonCodec::champions)
        set(v) = write("wrf_champions.json", JsonCodec.champions(v))

    var items: List<Item>
        get() = read("wrf_items.json", JsonCodec::items)
        set(v) = write("wrf_items.json", JsonCodec.items(v))

    var tiers: List<TierEntry>
        get() = read("wrf_tiers.json", JsonCodec::tiers)
        set(v) = write("wrf_tiers.json", JsonCodec.tiers(v))

    var patches: List<PatchPost>
        get() = read("patches.json", JsonCodec::patches)
        set(v) = write("patches.json", JsonCodec.patches(v))

    /** Cached guide HTML and its age in ms, or null when never fetched. */
    fun guideHtml(slug: String): Pair<String, Long>? {
        val f = guideFile(slug)
        return if (f.exists()) f.readText() to System.currentTimeMillis() - f.lastModified() else null
    }

    fun saveGuideHtml(slug: String, html: String) {
        guideFile(slug).parentFile?.mkdirs()
        write("guides/$slug.html", html)
    }

    private fun guideFile(slug: String) = File(dir, "guides/$slug.html")

    private fun <T> read(name: String, decode: (String) -> List<T>): List<T> {
        val f = File(dir, name)
        if (!f.exists()) return emptyList()
        return runCatching { decode(f.readText()) }.getOrDefault(emptyList())
    }

    /** Write through a temp file so a crash mid-write never leaves a half file behind. */
    private fun write(name: String, text: String) {
        val target = File(dir, name)
        val tmp = File(dir, "$name.tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(target)) {
            target.delete()
            tmp.renameTo(target)
        }
    }
}
