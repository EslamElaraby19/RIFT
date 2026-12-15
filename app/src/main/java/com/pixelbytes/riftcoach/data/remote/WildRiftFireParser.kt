package com.pixelbytes.riftcoach.data.remote

import com.pixelbytes.riftcoach.data.model.BuildSection
import com.pixelbytes.riftcoach.data.model.Champion
import com.pixelbytes.riftcoach.data.model.Entry
import com.pixelbytes.riftcoach.data.model.Guide
import com.pixelbytes.riftcoach.data.model.Item
import com.pixelbytes.riftcoach.data.model.Lane
import com.pixelbytes.riftcoach.data.model.Pick
import com.pixelbytes.riftcoach.data.model.RoleStat
import com.pixelbytes.riftcoach.data.model.SkillRow
import com.pixelbytes.riftcoach.data.model.TierEntry

/**
 * Parses wildriftfire.com HTML pages. Pure functions, no network, unit-tested against saved pages.
 * robots.txt disallows /json/ and /ajax/: never fetch those, only the public HTML pages below.
 */
object WildRiftFireParser {
    const val SITE = "https://www.wildriftfire.com"
    const val HOME_URL = "$SITE/"
    const val ITEMS_URL = "$SITE/item-list"
    const val TIERS_URL = "$SITE/tier-list"

    fun guideUrl(slug: String) = "$SITE/guide/$slug"

    /** Maps the site's lane names and lane icon file names to [Lane]. */
    fun laneOf(name: String): Lane? = when (name.lowercase()) {
        "baron", "solo" -> Lane.Baron
        "adc", "duo", "dragon" -> Lane.Dragon
        "mid" -> Lane.Mid
        "jungle" -> Lane.Jungle
        "support" -> Lane.Support
        else -> null
    }

    /** Home page: every champion with its per-lane win/pick/ban rates. */
    fun parseHome(html: String): List<Champion> =
        html.split("<div class=\"wf-home__champions__champion\" url='").drop(1).mapNotNull { card ->
            val name = find("champion__name\">([^<]+)<", card)?.let(::unescape) ?: return@mapNotNull null
            val roles = Regex(
                "data-win=\"([\\d.]+)\" data-pick=\"([\\d.]+)\" data-ban=\"([\\d.]+)\"[^>]*>\\s*<img src=\"/images/lanes/white-(\\w+)\\.png\"",
            ).findAll(card).mapNotNull { m ->
                val (win, pick, ban, lane) = m.destructured
                laneOf(lane)?.let { RoleStat(it, win.toDouble(), pick.toDouble(), ban.toDouble()) }
            }.toList()
            Champion(name, card.substringBefore("'"), find("champion__face\">\\s*<img src=\"([^\"]+)\"", card)?.let(::absolute).orEmpty(), roles)
        }

    /** A champion guide page: tier, counters, synergies, build sections and skill order. */
    fun parseGuide(slug: String, html: String): Guide {
        val counters = html.substringAfter("counters-mod counters", "").substringBefore("counters-mod synergies")
        val synergies = html.substringAfter("counters-mod synergies", "").substringBefore("wf-champion__stuart")
        val quickOrder = html.substringAfter("skills-mod__quick__order", "").substringBefore("skills-mod__abilities__row\"")
        return Guide(
            slug = slug,
            tier = Regex("Tier ([SABCD][+-]?) \\(([A-Za-z ]+)\\)").find(html)?.let { "${it.groupValues[1]} · ${it.groupValues[2]}" }.orEmpty(),
            counters = picks(counters),
            synergies = picks(synergies),
            build = sections(block(html, "wf-champion__data__items")) +
                sections(block(html, "wf-champion__data__spells")) +
                sections(block(html, "wf-champion__data__situational")),
            skills = Regex("alt='([^']+)'").findAll(quickOrder).map { unescape(it.groupValues[1]) }.toList(),
            skillRows = skillRows(html),
        )
    }

    /** /item-list: every item with its icon and category tags. Stats live behind /ajax/, which we may not fetch. */
    fun parseItems(html: String): List<Item> =
        html.split("class=\"ico-holder ajax-tooltip { t:'Item'").drop(1).mapNotNull { h ->
            val name = find("<span>([^<]+)</span>", h) ?: return@mapNotNull null
            Item(
                unescape(name),
                find("<img src=\"([^\"]+)\"", h)?.let(::absolute).orEmpty(),
                find("data-sort=\"([^\"]*)\"", h).orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() },
            )
        }.distinctBy { it.name }

    /** /tier-list: blocks `<div class="tier splus|s|a|b|c">` of champion links, each tagged with its lane. */
    fun parseTiers(html: String): List<TierEntry> =
        html.substringAfter("wf-tier-list__tiers__main", "").substringBefore("wf-tier-list__tiers__sidebar")
            .split("<div class=\"tier ").drop(1).flatMap { block ->
                val tier = block.substringBefore("\"").uppercase().replace("PLUS", "+")
                // Each champion is <a href="/guide/slug" class="ico-holder" data-role="Solo"> … </a>
                block.split("<a href=\"/guide/").drop(1).map { a ->
                    TierEntry(
                        tier = tier,
                        slug = a.substringBefore("\""),
                        name = find("<span>([^<]+)</span>", a)?.let(::unescape).orEmpty(),
                        lane = laneOf(find("data-role=\"(\\w+)\"", a).orEmpty()),
                        keystone = find("class=\"keystone\" src=\"([^\"]+)\"", a)?.let(::absolute).orEmpty(),
                        delta = when {
                            "tier-delta up" in a -> 1
                            "tier-delta down" in a -> -1
                            else -> 0
                        },
                    )
                }
            }

    private fun find(pattern: String, text: String): String? = Regex(pattern).find(text)?.groupValues?.get(1)

    private fun unescape(s: String) = s.replace("&#039;", "'").replace("&amp;", "&").replace("&quot;", "\"").trim()

    private fun absolute(src: String) = if (src.startsWith("http")) src else SITE + src

    /** Text from [start] to the next guide block, so a regex can't wander into the next section. */
    private fun block(html: String, start: String, end: String = "wf-champion__data__"): String {
        val i = html.indexOf(start).takeIf { it >= 0 } ?: return ""
        val j = html.indexOf(end, i + start.length).takeIf { it >= 0 } ?: html.length
        return html.substring(i, j)
    }

    private fun picks(block: String) = Regex(
        "white-(\\w+)\\.png\"[^>]*>\\s*</div>\\s*<a href=\"/guide/([a-z0-9-]+)\"[^>]*title=\"([^\"]+)\">\\s*<img class=\"champion\" src=\"([^\"]+)\"",
    ).findAll(block).map { m ->
        val (lane, slug, name, icon) = m.destructured
        Pick(unescape(name), slug, absolute(icon), laneOf(lane))
    }.toList()

    /** Headings ("Core Items", "Runes", "vs Shielding") each followed by the entries under them. */
    private fun sections(block: String): List<BuildSection> {
        // Build sections use class="heading"; situational ones use name="situation".
        val heads = Regex("(?:class=\"heading\"|name=\"situation\")>([^<]+)<").findAll(block).toList()
        return heads.mapIndexed { i, h ->
            val body = block.substring(h.range.last, heads.getOrNull(i + 1)?.range?.first ?: block.length)
            val entries = body.split("class=\"ico-holder\"").drop(1).mapNotNull { holder ->
                val name = find("class=\"name\">([^<]+)<", holder) ?: return@mapNotNull null
                Entry(unescape(name), find("<img[^>]*src=\"([^\"]+)\"", holder)?.let(::absolute).orEmpty())
            }
            BuildSection(unescape(h.groupValues[1]), entries)
        }.filter { it.entries.isNotEmpty() }
    }

    /** Q/W/E/R rows of the skill grid. The passive row has a different class and is skipped. */
    private fun skillRows(html: String) =
        html.split("<div class=\"skills-mod__abilities__row\">").drop(1).mapNotNull { row ->
            val body = row.substringBefore("</ul>")
            val name = find("<span>([^<]+)</span>", body) ?: return@mapNotNull null
            SkillRow(
                unescape(name),
                find("<img src=\"([^\"]+)\"", body)?.let(::absolute).orEmpty(),
                Regex("level=\"(\\d+)\" class=\"lit\"").findAll(body).map { it.groupValues[1].toInt() }.toList(),
            )
        }
}
