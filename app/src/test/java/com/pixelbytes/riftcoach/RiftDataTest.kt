package com.pixelbytes.riftcoach

import org.junit.Assert.assertEquals
import org.junit.Test

class RiftDataTest {
    private fun fixture(name: String) = javaClass.classLoader!!.getResource(name).readText()

    // Real page saved from the official site on 2026-12-14.
    @Test fun officialPatchPostsParse() {
        val posts = RiftData.parsePatchPosts(fixture("news.html"))
        assertEquals("Wild Rift Patch Notes 7.3h", posts.first().title)
        assertEquals("https://wildrift.leagueoflegends.com/en-us/news/game-updates/wild-rift-patch-notes-7-3h", posts.first().url)
    }
}
