package com.pixelbytes.riftcoach.data.local

import com.pixelbytes.riftcoach.data.model.Champion
import com.pixelbytes.riftcoach.data.model.Item
import com.pixelbytes.riftcoach.data.model.Lane
import com.pixelbytes.riftcoach.data.model.PatchPost
import com.pixelbytes.riftcoach.data.model.RoleStat
import com.pixelbytes.riftcoach.data.model.TierEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class JsonCodecTest {
    @Test
    fun everyCacheRoundTrips() {
        val champs = listOf(Champion("Cho'Gath", "chogath", "https://x/c.png", listOf(RoleStat(Lane.Baron, 50.1, 2.0, 3.5))))
        assertEquals(champs, JsonCodec.champions(JsonCodec.champions(champs)))

        val items = listOf(Item("Luden's Echo", "https://x/l.png", listOf("Magic")))
        assertEquals(items, JsonCodec.items(JsonCodec.items(items)))

        val tiers = listOf(TierEntry("S+", "ezreal", "Ezreal", Lane.Dragon, "https://x/k.png", 1), TierEntry("C", "x", "X", null, "", 0))
        assertEquals(tiers, JsonCodec.tiers(JsonCodec.tiers(tiers)))

        val posts = listOf(PatchPost("Patch Notes 7.3h", "https://x/p", "2026-12-09T10:00:00.000Z"))
        assertEquals(posts, JsonCodec.patches(JsonCodec.patches(posts)))
    }

    @Test
    fun unknownLaneInOldCacheIsDropped() {
        val json = """[{"name":"A","slug":"a","icon":"","roles":[{"lane":"Top","win":1,"pick":1,"ban":1}]}]"""
        assertEquals(emptyList<RoleStat>(), JsonCodec.champions(json).first().roles)
    }
}
