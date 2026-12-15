package com.pixelbytes.riftcoach.data

import com.pixelbytes.riftcoach.data.local.DiskCache
import com.pixelbytes.riftcoach.data.model.Champion
import com.pixelbytes.riftcoach.data.model.Guide
import com.pixelbytes.riftcoach.data.model.Item
import com.pixelbytes.riftcoach.data.model.PatchPost
import com.pixelbytes.riftcoach.data.model.TierEntry
import com.pixelbytes.riftcoach.data.remote.Http
import com.pixelbytes.riftcoach.data.remote.OfficialSiteParser
import com.pixelbytes.riftcoach.data.remote.WildRiftFireParser
import com.pixelbytes.riftcoach.data.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Everything the app shows, from the disk cache first and the network on [sync]. The single source of game data. */
class RiftRepository(private val cache: DiskCache, private val settings: Settings) {

    /** Snapshot of the cached lists, cheap enough to read on screen start. */
    data class Snapshot(
        val champions: List<Champion>,
        val items: List<Item>,
        val tiers: List<TierEntry>,
        val patches: List<PatchPost>,
        val syncedAt: Long,
    ) {
        companion object {
            val EMPTY = Snapshot(emptyList(), emptyList(), emptyList(), emptyList(), 0)
        }
    }

    suspend fun cached(): Snapshot = withContext(Dispatchers.IO) {
        Snapshot(cache.champions, cache.items, cache.tiers, cache.patches, settings.syncedAt)
    }

    /** True when the cache is older than [SYNC_EVERY_MS] or a list is missing. */
    fun needsSync(s: Snapshot) =
        System.currentTimeMillis() - s.syncedAt > SYNC_EVERY_MS || s.champions.isEmpty() || s.items.isEmpty() || s.tiers.isEmpty()

    /**
     * Refreshes every list. Champions are required; the other lists keep their cached copy when
     * their page fails, so one broken page never empties the app.
     */
    suspend fun sync(): Snapshot = withContext(Dispatchers.IO) {
        val champions = WildRiftFireParser.parseHome(Http.get(WildRiftFireParser.HOME_URL))
        if (champions.isEmpty()) throw IOException("WildRiftFire returned no champions")
        cache.champions = champions
        runCatching { WildRiftFireParser.parseItems(Http.get(WildRiftFireParser.ITEMS_URL)) }.onSuccess { cache.items = it }
        runCatching { WildRiftFireParser.parseTiers(Http.get(WildRiftFireParser.TIERS_URL)) }.onSuccess { cache.tiers = it }
        runCatching { OfficialSiteParser.parsePatchPosts(Http.get(OfficialSiteParser.NEWS_URL)).take(PATCH_POSTS) }
            .onSuccess { cache.patches = it }
        settings.syncedAt = System.currentTimeMillis()
        cached()
    }

    /** A champion's guide: from a cache at most [GUIDE_MAX_AGE_MS] old, else the network, else a stale copy when offline. */
    suspend fun guide(slug: String): Guide = withContext(Dispatchers.IO) {
        val cached = cache.guideHtml(slug)
        val html = if (cached != null && cached.second < GUIDE_MAX_AGE_MS) {
            cached.first
        } else {
            try {
                Http.get(WildRiftFireParser.guideUrl(slug)).also { cache.saveGuideHtml(slug, it) }
            } catch (e: IOException) {
                cached?.first ?: throw e
            }
        }
        WildRiftFireParser.parseGuide(slug, html)
    }

    private companion object {
        const val SYNC_EVERY_MS = 12 * 60 * 60 * 1000L
        const val GUIDE_MAX_AGE_MS = 24 * 60 * 60 * 1000L
        const val PATCH_POSTS = 6
    }
}
