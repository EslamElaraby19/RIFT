package com.pixelbytes.riftcoach.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test

/** Runs against the game-updates page saved from the official site on 2026-12-14. */
class OfficialSiteParserTest {
    private fun fixture(name: String) = javaClass.classLoader!!.getResource(name).readText()

    @Test
    fun patchPostsNewestFirstWithAbsoluteUrls() {
        val posts = OfficialSiteParser.parsePatchPosts(fixture("news.html"))
        assertEquals("Wild Rift Patch Notes 7.3h", posts.first().title)
        assertEquals("https://wildrift.leagueoflegends.com/en-us/news/game-updates/wild-rift-patch-notes-7-3h", posts.first().url)
        assertEquals(posts.sortedByDescending { it.date }, posts)
    }
}
