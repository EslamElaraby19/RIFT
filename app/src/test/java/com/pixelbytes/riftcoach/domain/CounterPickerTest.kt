package com.pixelbytes.riftcoach.domain

import com.pixelbytes.riftcoach.data.model.Champion
import com.pixelbytes.riftcoach.data.model.Guide
import com.pixelbytes.riftcoach.data.model.Lane
import com.pixelbytes.riftcoach.data.model.Pick
import com.pixelbytes.riftcoach.data.model.RoleStat
import org.junit.Assert.assertEquals
import org.junit.Test

class CounterPickerTest {
    private fun pick(name: String, lane: Lane) = Pick(name, name.lowercase(), "", lane)
    private fun guide(slug: String, vararg counters: Pick) = Guide(slug, "", counters.toList(), emptyList(), emptyList(), emptyList())

    @Test
    fun sharedCountersInLaneRankFirst() {
        val enemies = listOf(
            guide("ahri", pick("Annie", Lane.Mid), pick("Syndra", Lane.Mid), pick("Garen", Lane.Baron)),
            guide("zed", pick("Syndra", Lane.Mid), pick("Lux", Lane.Mid)),
        )
        val champions = listOf(
            Champion("Ahri", "ahri", "", emptyList()),
            Champion("Zed", "zed", "", emptyList()),
            Champion("Annie", "annie", "", listOf(RoleStat(Lane.Mid, 49.0, 1.0, 1.0))),
            Champion("Lux", "lux", "", listOf(RoleStat(Lane.Mid, 52.0, 1.0, 1.0))),
        )
        val r = CounterPicker.suggest(enemies, Lane.Mid, champions)
        assertEquals(listOf("Syndra", "Lux", "Annie", "Garen"), r.map { it.pick.name })
        assertEquals(listOf("Ahri", "Zed"), r.first().counters)
    }

    @Test
    fun enemiesAreNeverSuggested() {
        val enemies = listOf(guide("ahri", pick("Zed", Lane.Mid)), guide("zed", pick("Lux", Lane.Mid)))
        val r = CounterPicker.suggest(enemies, Lane.Mid, emptyList())
        assertEquals(listOf("Lux"), r.map { it.pick.name })
    }
}
