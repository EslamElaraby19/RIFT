package com.pixelbytes.riftcoach.data.local

import com.pixelbytes.riftcoach.data.model.Champion
import com.pixelbytes.riftcoach.data.model.Item
import com.pixelbytes.riftcoach.data.model.Lane
import com.pixelbytes.riftcoach.data.model.PatchPost
import com.pixelbytes.riftcoach.data.model.RoleStat
import com.pixelbytes.riftcoach.data.model.TierEntry
import org.json.JSONArray
import org.json.JSONObject

/**
 * JSON for the on-disk caches. Field names are a stored format: renaming one loses the cache
 * (harmless, it refills on the next sync, but don't do it casually).
 */
object JsonCodec {
    fun champions(list: List<Champion>): String = array(list) { c ->
        JSONObject().put("name", c.name).put("slug", c.slug).put("icon", c.icon).put("roles", JSONArray(c.roles.map {
            JSONObject().put("lane", it.lane.name).put("win", it.win).put("pick", it.pick).put("ban", it.ban)
        }))
    }

    fun champions(json: String): List<Champion> = objects(json).map { o ->
        Champion(o.getString("name"), o.getString("slug"), o.getString("icon"), objects(o.getJSONArray("roles")).mapNotNull { r ->
            lane(r.getString("lane"))?.let { RoleStat(it, r.getDouble("win"), r.getDouble("pick"), r.getDouble("ban")) }
        })
    }

    fun items(list: List<Item>): String = array(list) { JSONObject().put("name", it.name).put("icon", it.icon).put("tags", JSONArray(it.tags)) }

    fun items(json: String): List<Item> = objects(json).map { o ->
        val tags = o.getJSONArray("tags")
        Item(o.getString("name"), o.getString("icon"), List(tags.length()) { tags.getString(it) })
    }

    fun tiers(list: List<TierEntry>): String = array(list) {
        JSONObject().put("tier", it.tier).put("slug", it.slug).put("name", it.name)
            .put("lane", it.lane?.name.orEmpty()).put("keystone", it.keystone).put("delta", it.delta)
    }

    fun tiers(json: String): List<TierEntry> = objects(json).map { o ->
        TierEntry(o.getString("tier"), o.getString("slug"), o.getString("name"), lane(o.getString("lane")), o.getString("keystone"), o.getInt("delta"))
    }

    fun patches(list: List<PatchPost>): String = array(list) { JSONObject().put("title", it.title).put("url", it.url).put("date", it.date) }

    fun patches(json: String): List<PatchPost> = objects(json).map { PatchPost(it.getString("title"), it.getString("url"), it.getString("date")) }

    private fun lane(name: String) = Lane.entries.firstOrNull { it.name == name }

    private fun <T> array(list: List<T>, toJson: (T) -> JSONObject) = JSONArray(list.map(toJson)).toString()

    private fun objects(json: String) = objects(JSONArray(json))

    private fun objects(a: JSONArray) = List(a.length()) { a.getJSONObject(it) }
}
