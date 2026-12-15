package com.pixelbytes.riftcoach

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class PatchPost(val title: String, val url: String, val date: String)

/** Official patch notes list from wildrift.leagueoflegends.com (its Next.js pages embed data as JSON). */
object RiftData {
    private const val SITE = "https://wildrift.leagueoflegends.com"

    private fun blades(html: String): JSONArray {
        val start = html.indexOf("id=\"__NEXT_DATA__\"").takeIf { it >= 0 } ?: error("Site layout changed: no __NEXT_DATA__")
        val open = html.indexOf('>', start) + 1
        return JSONObject(html.substring(open, html.indexOf("</script>", open)))
            .getJSONObject("props").getJSONObject("pageProps").getJSONObject("page").getJSONArray("blades")
    }

    /** Patch notes and previews, newest first. */
    fun parsePatchPosts(html: String): List<PatchPost> {
        val out = mutableListOf<PatchPost>()
        val b = blades(html)
        for (i in 0 until b.length()) {
            val items = b.getJSONObject(i).optJSONArray("items") ?: continue
            for (j in 0 until items.length()) {
                val it = items.getJSONObject(j)
                val title = it.optString("title")
                val url = it.optJSONObject("action")?.optJSONObject("payload")?.optString("url").orEmpty()
                if (!title.contains("patch", ignoreCase = true) || url.isEmpty()) continue
                out += PatchPost(title, if (url.startsWith("http")) url else SITE + url, it.optString("publishedAt"))
            }
        }
        return out.distinctBy { it.url }.sortedByDescending { it.date }
    }

    fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14)")
        c.connectTimeout = 15_000; c.readTimeout = 20_000
        try {
            if (c.responseCode !in 200..299) error("HTTP ${c.responseCode} for $url")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }

    fun fetchPatchPosts() = parsePatchPosts(get("$SITE/en-us/news/game-updates/"))

    /** Champion list + stats from WildRiftFire and the newest official patch posts. */
    fun sync(store: Store) {
        val champs = WildRiftFire.fetchChamps()
        if (champs.isEmpty()) error("WildRiftFire returned no champions")
        store.champions = champs
        store.items = runCatching { WildRiftFire.fetchItems() }.getOrDefault(store.items)
        store.tiers = runCatching { WildRiftFire.fetchTiers() }.getOrDefault(store.tiers)
        store.patches = runCatching { fetchPatchPosts().take(6) }.getOrDefault(store.patches)
        store.syncedAt = System.currentTimeMillis()
    }
}

/** Local cache in filesDir (wrf_champions.json, patches.json, guides/) plus settings in prefs. */
class Store(ctx: Context) {
    val dir: File = ctx.filesDir
    private val prefs = ctx.getSharedPreferences("coach", Context.MODE_PRIVATE)

    var role: String
        get() = prefs.getString("role", "Mid").orEmpty()
        set(v) = prefs.edit().putString("role", v).apply()
    /** 0 system, 1 light, 2 dark */
    var themeMode: Int
        get() = prefs.getInt("themeMode", 2)
        set(v) = prefs.edit().putInt("themeMode", v).apply()
    var palette: Int
        get() = prefs.getInt("palette", 0)
        set(v) = prefs.edit().putInt("palette", v).apply()
    var amoled: Boolean
        get() = prefs.getBoolean("amoled", false)
        set(v) = prefs.edit().putBoolean("amoled", v).apply()
    var gridCols: Int
        get() = prefs.getInt("gridCols", 3)
        set(v) = prefs.edit().putInt("gridCols", v).apply()
    var syncedAt: Long
        get() = prefs.getLong("wrfSyncedAt", 0)
        set(v) = prefs.edit().putLong("wrfSyncedAt", v).apply()

    var champions: List<Champ>
        get() = File(dir, "wrf_champions.json").takeIf { it.exists() }?.let { WildRiftFire.fromJson(it.readText()) }.orEmpty()
        set(v) = write("wrf_champions.json", WildRiftFire.toJson(v))
    var items: List<Item>
        get() = File(dir, "wrf_items.json").takeIf { it.exists() }?.let { WildRiftFire.itemsFromJson(it.readText()) }.orEmpty()
        set(v) = write("wrf_items.json", WildRiftFire.itemsToJson(v))
    var tiers: List<TierEntry>
        get() = File(dir, "wrf_tiers.json").takeIf { it.exists() }?.let { WildRiftFire.tiersFromJson(it.readText()) }.orEmpty()
        set(v) = write("wrf_tiers.json", WildRiftFire.tiersToJson(v))
    var patches: List<PatchPost>
        get() = File(dir, "patches.json").takeIf { it.exists() }?.let { f ->
            val a = JSONArray(f.readText())
            List(a.length()) { a.getJSONObject(it).run { PatchPost(getString("title"), getString("url"), getString("date")) } }
        }.orEmpty()
        set(v) = write("patches.json", JSONArray(v.map { JSONObject().put("title", it.title).put("url", it.url).put("date", it.date) }).toString())

    fun guide(slug: String) = WildRiftFire.guide(dir, slug)

    private fun write(name: String, text: String) {
        val tmp = File(dir, "$name.tmp")
        tmp.writeText(text)
        tmp.renameTo(File(dir, name))
    }
}
