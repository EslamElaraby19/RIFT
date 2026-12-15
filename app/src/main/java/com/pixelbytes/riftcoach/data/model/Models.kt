package com.pixelbytes.riftcoach.data.model

/** Wild Rift lanes. Names are stored in prefs and JSON caches, so never rename an entry. */
enum class Lane { Baron, Jungle, Mid, Dragon, Support }

/** Win/pick/ban rates of a champion in one lane, in percent. */
data class RoleStat(val lane: Lane, val win: Double, val pick: Double, val ban: Double)

/** A champion as listed on WildRiftFire's home page. [slug] is its guide URL id ("aurelion-sol"). */
data class Champion(val name: String, val slug: String, val icon: String, val roles: List<RoleStat>) {
    fun winIn(lane: Lane): Double? = roles.firstOrNull { it.lane == lane }?.win
}

/** A champion named inside a guide (a counter or a synergy) with the lane WildRiftFire tags it with. */
data class Pick(val name: String, val slug: String, val icon: String, val lane: Lane?)

/** An item, rune or summoner spell with its icon. */
data class Entry(val name: String, val icon: String)

/** A headed group of entries in a guide ("Core Items", "Runes", "vs Shielding"). */
data class BuildSection(val heading: String, val entries: List<Entry>)

/** One ability row of the skill order grid: the levels (1–15) that put a point in it. */
data class SkillRow(val name: String, val icon: String, val levels: List<Int>)

/** Everything a WildRiftFire champion guide says. */
data class Guide(
    val slug: String,
    val tier: String,
    val counters: List<Pick>,
    val synergies: List<Pick>,
    val build: List<BuildSection>,
    val skills: List<String>,
    val skillRows: List<SkillRow> = emptyList(),
)

data class Item(val name: String, val icon: String, val tags: List<String>)

/** One champion on the tier list. [delta]: 1 moved up this patch, -1 down, 0 unchanged. */
data class TierEntry(val tier: String, val slug: String, val name: String, val lane: Lane?, val keystone: String, val delta: Int)

/** An official patch notes or preview article. [date] is ISO-8601. */
data class PatchPost(val title: String, val url: String, val date: String)
