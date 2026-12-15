package com.pixelbytes.riftcoach.domain

import com.pixelbytes.riftcoach.data.model.Champion
import com.pixelbytes.riftcoach.data.model.Guide
import com.pixelbytes.riftcoach.data.model.Lane
import com.pixelbytes.riftcoach.data.model.Pick

/** A suggested pick and the names of the enemies it counters. */
data class Suggestion(val pick: Pick, val counters: List<String>)

/** Turns the enemies' "countered by" lists into a ranked pick list for one lane. */
object CounterPicker {
    /**
     * Ranking: champions who play [lane] first, then those who counter more of the enemies,
     * then the higher win rate in [lane]. Champions already on the enemy team are dropped.
     */
    fun suggest(enemies: List<Guide>, lane: Lane, champions: List<Champion>): List<Suggestion> {
        val bySlug = champions.associateBy { it.slug }
        val taken = enemies.map { it.slug }.toSet()
        return enemies
            .flatMap { g -> g.counters.map { it to (bySlug[g.slug]?.name ?: g.slug) } }
            .filter { it.first.slug !in taken }
            .groupBy { it.first.slug }
            .map { (_, hits) -> Suggestion(hits.first().first, hits.map { it.second }.distinct()) }
            .sortedWith(
                compareByDescending<Suggestion> { it.pick.lane == lane }
                    .thenByDescending { it.counters.size }
                    .thenByDescending { bySlug[it.pick.slug]?.winIn(lane) ?: 0.0 },
            )
    }
}
