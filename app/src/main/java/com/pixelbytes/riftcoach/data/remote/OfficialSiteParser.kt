package com.pixelbytes.riftcoach.data.remote

import com.pixelbytes.riftcoach.data.model.PatchPost
import org.json.JSONArray
import org.json.JSONObject

/** Parses wildrift.leagueoflegends.com pages. They are Next.js pages that embed their data as JSON. */
object OfficialSiteParser {
    const val SITE = "https://wildrift.leagueoflegends.com"
    const val NEWS_URL = "$SITE/en-us/news/game-updates/"

    /** Patch notes and previews from the game-updates page, newest first. */
    fun parsePatchPosts(html: String): List<PatchPost> {
        val out = mutableListOf<PatchPost>()
        val blades = blades(html)
        for (i in 0 until blades.length()) {
            val items = blades.getJSONObject(i).optJSONArray("items") ?: continue
            for (j in 0 until items.length()) {
                val card = items.getJSONObject(j)
                val title = card.optString("title")
                val url = card.optJSONObject("action")?.optJSONObject("payload")?.optString("url").orEmpty()
                if (!title.contains("patch", ignoreCase = true) || url.isEmpty()) continue
                out += PatchPost(title, if (url.startsWith("http")) url else SITE + url, card.optString("publishedAt"))
            }
        }
        return out.distinctBy { it.url }.sortedByDescending { it.date }
    }

    private fun blades(html: String): JSONArray {
        val start = html.indexOf("id=\"__NEXT_DATA__\"")
        require(start >= 0) { "Site layout changed: no __NEXT_DATA__" }
        val open = html.indexOf('>', start) + 1
        return JSONObject(html.substring(open, html.indexOf("</script>", open)))
            .getJSONObject("props").getJSONObject("pageProps").getJSONObject("page").getJSONArray("blades")
    }
}
