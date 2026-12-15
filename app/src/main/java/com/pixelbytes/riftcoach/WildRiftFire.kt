package com.pixelbytes.riftcoach

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Lane stats from the WildRiftFire home page. lane = Baron / Jungle / Mid / Dragon / Support. */
data class RoleStat(val lane: String, val win: Double, val pick: Double, val ban: Double)
data class Champ(val name: String, val slug: String, val icon: String, val roles: List<RoleStat>)
/** A champion shown inside a guide (counter or synergy), with the lane WildRiftFire tags it with. */
data class Pick(val name: String, val slug: String, val icon: String, val lane: String)
/** An item, rune or spell with its icon. */
data class Entry(val name: String, val icon: String)
data class Section(val heading: String, val entries: List<Entry>) { val names get() = entries.map { it.name } }
/** One ability row of the skill order grid: which of levels 1–15 put a point in it. */
data class SkillRow(val name: String, val icon: String, val levels: List<Int>)
data class Item(val name: String, val icon: String, val tags: List<String>)
/** One champion on the tier list. delta: 1 moved up this patch, -1 down, 0 unchanged. */
data class TierEntry(val tier: String, val slug: String, val name: String, val lane: String, val keystone: String, val delta: Int)
data class Guide(
    val slug: String, val tier: String,
    val counters: List<Pick>, val synergies: List<Pick>,
    val build: List<Section>, val skills: List<String>, val skillRows: List<SkillRow> = emptyList(),
) { val url get() = "${WildRiftFire.SITE}/guide/$slug" }

/**
 * All game data comes from wildriftfire.com pages (HTML only; robots.txt disallows /json/ and /ajax/, which we never touch).
 * The champion list is one page; guides are fetched one champion at a time when needed and cached for a day.
 */
object WildRiftFire {
    const val SITE = "https://www.wildriftfire.com"
    private const val DAY = 24 * 60 * 60 * 1000L

    fun laneOf(file: String) = when (file.lowercase()) {
        "baron", "solo" -> "Baron"; "adc", "duo", "dragon" -> "Dragon"
        "mid" -> "Mid"; "jungle" -> "Jungle"; "support" -> "Support"; else -> ""
    }

    private fun unescape(s: String) = s.replace("&#039;", "'").replace("&amp;", "&").replace("&quot;", "\"").trim()

    private fun absolute(src: String) = if (src.startsWith("http")) src else SITE + src

    fun parseHome(html: String): List<Champ> = html.split("<div class=\"wf-home__champions__champion\" url='").drop(1).mapNotNull { card ->
        val slug = card.substringBefore("'")
        val name = Regex("champion__name\">([^<]+)<").find(card)?.groupValues?.get(1)?.let(::unescape) ?: return@mapNotNull null
        val icon = Regex("champion__face\">\\s*<img src=\"([^\"]+)\"").find(card)?.groupValues?.get(1)?.let(::absolute).orEmpty()
        val roles = Regex("data-win=\"([\\d.]+)\" data-pick=\"([\\d.]+)\" data-ban=\"([\\d.]+)\"[^>]*>\\s*<img src=\"/images/lanes/white-(\\w+)\\.png\"")
            .findAll(card).map { m ->
                val (w, p, b, lane) = m.destructured
                RoleStat(laneOf(lane), w.toDouble(), p.toDouble(), b.toDouble())
            }.filter { it.lane.isNotEmpty() }.toList()
        Champ(name, slug, icon, roles)
    }

    /** Text between [start] and the next block marker, so a regex can't wander into the next section. */
    private fun block(html: String, start: String, end: String = "wf-champion__data__"): String {
        val i = html.indexOf(start).takeIf { it >= 0 } ?: return ""
        val j = html.indexOf(end, i + start.length).takeIf { it >= 0 } ?: html.length
        return html.substring(i, j)
    }

    private fun picks(block: String) = Regex(
        "white-(\\w+)\\.png\"[^>]*>\\s*</div>\\s*<a href=\"/guide/([a-z0-9-]+)\"[^>]*title=\"([^\"]+)\">\\s*<img class=\"champion\" src=\"([^\"]+)\""
    ).findAll(block).map { m ->
        val (lane, slug, name, icon) = m.destructured
        Pick(unescape(name), slug, absolute(icon), laneOf(lane))
    }.toList()

    /** Headings ("Core Items", "Runes"…) each followed by the item/rune names under them. */
    private fun sections(block: String): List<Section> {
        // Build sections use class="heading"; situational ones use name="situation" ("vs Shielding").
        val heads = Regex("(?:class=\"heading\"|name=\"situation\")>([^<]+)<").findAll(block).toList()
        return heads.mapIndexed { i, h ->
            val body = block.substring(h.range.last, heads.getOrNull(i + 1)?.range?.first ?: block.length)
            val entries = body.split("class=\"ico-holder\"").drop(1).mapNotNull { holder ->
                val name = Regex("class=\"name\">([^<]+)<").find(holder)?.groupValues?.get(1) ?: return@mapNotNull null
                Entry(unescape(name), Regex("<img[^>]*src=\"([^\"]+)\"").find(holder)?.groupValues?.get(1)?.let(::absolute).orEmpty())
            }
            Section(unescape(h.groupValues[1]), entries)
        }.filter { it.entries.isNotEmpty() }
    }

    /** Q/W/E/R rows of the skill order grid (the passive row has no level cells and is skipped). */
    private fun skillRows(html: String) = html.split("<div class=\"skills-mod__abilities__row\">").drop(1).mapNotNull { row ->
        val body = row.substringBefore("</ul>")
        val name = Regex("<span>([^<]+)</span>").find(body)?.groupValues?.get(1) ?: return@mapNotNull null
        SkillRow(
            unescape(name),
            Regex("<img src=\"([^\"]+)\"").find(body)?.groupValues?.get(1)?.let(::absolute).orEmpty(),
            Regex("level=\"(\\d+)\" class=\"lit\"").findAll(body).map { it.groupValues[1].toInt() }.toList(),
        )
    }

    fun parseItems(html: String): List<Item> = html.split("class=\"ico-holder ajax-tooltip { t:'Item'").drop(1).mapNotNull { h ->
        val name = Regex("<span>([^<]+)</span>").find(h)?.groupValues?.get(1) ?: return@mapNotNull null
        Item(
            unescape(name),
            Regex("<img src=\"([^\"]+)\"").find(h)?.groupValues?.get(1)?.let(::absolute).orEmpty(),
            Regex("data-sort=\"([^\"]*)\"").find(h)?.groupValues?.get(1).orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() },
        )
    }.distinctBy { it.name }

    fun fetchItems(): List<Item> = parseItems(RiftData.get("$SITE/item-list"))

    /** /tier-list: blocks <div class="tier splus|s|a|b|c"> of champion links, each tagged with its lane. */
    fun parseTiers(html: String): List<TierEntry> =
        html.substringAfter("wf-tier-list__tiers__main", "").substringBefore("wf-tier-list__tiers__sidebar")
            .split("<div class=\"tier ").drop(1).flatMap { block ->
                val tier = block.substringBefore("\"").uppercase().replace("PLUS", "+")
                // Each champion is <a href="/guide/slug" class="ico-holder" data-role="Solo"> … </a>
                block.split("<a href=\"/guide/").drop(1).map { a ->
                    TierEntry(
                        tier = tier, slug = a.substringBefore("\""),
                        name = Regex("<span>([^<]+)</span>").find(a)?.groupValues?.get(1)?.let(::unescape).orEmpty(),
                        lane = laneOf(Regex("data-role=\"(\\w+)\"").find(a)?.groupValues?.get(1).orEmpty()),
                        keystone = Regex("class=\"keystone\" src=\"([^\"]+)\"").find(a)?.groupValues?.get(1)?.let(::absolute).orEmpty(),
                        delta = when { "tier-delta up" in a -> 1; "tier-delta down" in a -> -1; else -> 0 },
                    )
                }
            }

    fun fetchTiers(): List<TierEntry> = parseTiers(RiftData.get("$SITE/tier-list"))

    fun tiersToJson(t: List<TierEntry>) = JSONArray(t.map {
        JSONObject().put("tier", it.tier).put("slug", it.slug).put("name", it.name).put("lane", it.lane).put("keystone", it.keystone).put("delta", it.delta)
    }).toString()

    fun tiersFromJson(s: String): List<TierEntry> {
        val a = JSONArray(s)
        return List(a.length()) { i ->
            a.getJSONObject(i).run { TierEntry(getString("tier"), getString("slug"), getString("name"), getString("lane"), getString("keystone"), getInt("delta")) }
        }
    }

    fun parseGuide(slug: String, html: String): Guide {
        val countersBlock = html.substringAfter("counters-mod counters", "").substringBefore("counters-mod synergies")
        val synergyBlock = html.substringAfter("counters-mod synergies", "").substringBefore("wf-champion__stuart")
        val quick = html.substringAfter("skills-mod__quick__order", "").substringBefore("skills-mod__abilities__row\"")
        return Guide(
            slug = slug,
            tier = Regex("Tier ([SABCD][+-]?) \\(([A-Za-z ]+)\\)").find(html)?.let { "${it.groupValues[1]} · ${it.groupValues[2]}" }.orEmpty(),
            counters = picks(countersBlock),
            synergies = picks(synergyBlock),
            build = sections(block(html, "wf-champion__data__items")) +
                sections(block(html, "wf-champion__data__spells")) +
                sections(block(html, "wf-champion__data__situational")),
            skills = Regex("alt='([^']+)'").findAll(quick).map { unescape(it.groupValues[1]) }.toList(),
            skillRows = skillRows(html),
        )
    }

    /**
     * Who to pick into these enemies: each enemy's "countered by" champions, ranked by how many enemies
     * they counter, then by their win rate in [lane]. Champions in [lane] come first; the rest follow.
     */
    fun suggest(enemies: List<Guide>, lane: String, champs: List<Champ>): List<Pair<Pick, List<String>>> {
        val win = champs.associate { c -> c.slug to (c.roles.firstOrNull { it.lane == lane }?.win ?: 0.0) }
        val names = champs.associate { it.slug to it.name }
        val taken = enemies.map { it.slug }.toSet()
        return enemies.flatMap { g -> g.counters.map { it to (names[g.slug] ?: g.slug) } }
            .filter { it.first.slug !in taken }
            .groupBy { it.first.slug }
            .map { (_, hits) -> hits.first().first to hits.map { it.second }.distinct() }
            .sortedWith(compareByDescending<Pair<Pick, List<String>>> { it.first.lane == lane }
                .thenByDescending { it.second.size }
                .thenByDescending { win[it.first.slug] ?: 0.0 })
    }

    // ---------- network + cache ----------

    fun fetchChamps(): List<Champ> = parseHome(RiftData.get("$SITE/"))

    /** Cached guide HTML (a day old at most); falls back to a stale copy when offline. */
    fun guide(cacheDir: File, slug: String): Guide {
        val f = File(cacheDir, "guides/$slug.html")
        val fresh = f.exists() && System.currentTimeMillis() - f.lastModified() < DAY
        val html = if (fresh) f.readText() else runCatching {
            RiftData.get("$SITE/guide/$slug").also { f.parentFile?.mkdirs(); f.writeText(it) }
        }.getOrElse { if (f.exists()) f.readText() else throw it }
        return parseGuide(slug, html)
    }

    fun toJson(c: List<Champ>) = JSONArray(c.map { ch ->
        JSONObject().put("name", ch.name).put("slug", ch.slug).put("icon", ch.icon).put("roles", JSONArray(ch.roles.map {
            JSONObject().put("lane", it.lane).put("win", it.win).put("pick", it.pick).put("ban", it.ban)
        }))
    }).toString()

    fun itemsToJson(items: List<Item>) = JSONArray(items.map {
        JSONObject().put("name", it.name).put("icon", it.icon).put("tags", JSONArray(it.tags))
    }).toString()

    fun itemsFromJson(s: String): List<Item> {
        val a = JSONArray(s)
        return List(a.length()) { i ->
            val o = a.getJSONObject(i); val t = o.getJSONArray("tags")
            Item(o.getString("name"), o.getString("icon"), List(t.length()) { t.getString(it) })
        }
    }

    fun fromJson(s: String): List<Champ> {
        val a = JSONArray(s)
        return List(a.length()) { i ->
            val o = a.getJSONObject(i)
            val r = o.getJSONArray("roles")
            Champ(o.getString("name"), o.getString("slug"), o.getString("icon"), List(r.length()) { k ->
                val x = r.getJSONObject(k); RoleStat(x.getString("lane"), x.getDouble("win"), x.getDouble("pick"), x.getDouble("ban"))
            })
        }
    }
}
