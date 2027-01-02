package com.bluffsy.game.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class CustomList(val id: String, val name: String, val words: List<String>)

data class Played(
    val at: Long,
    val word: String,
    val category: String,
    val mode: String,
    val players: Int,
    val impostors: List<String>,
    /** "crew", "imp" or "ghost" */
    val win: String,
    val seconds: Int,
)

/** JSON in and out of SharedPreferences. Kept free of Android types so unit tests can run it. */
object Codec {
    fun strings(json: String?): List<String> = try {
        val a = JSONArray(json ?: "[]")
        (0 until a.length()).map { a.getString(it) }
    } catch (e: Exception) {
        emptyList()
    }

    fun strings(list: List<String>): String = JSONArray().apply { list.forEach { put(it) } }.toString()

    fun lists(json: String?): List<CustomList> = try {
        val a = JSONArray(json ?: "[]")
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            val w = o.optJSONArray("w") ?: JSONArray()
            CustomList(o.getString("id"), o.getString("name"), (0 until w.length()).map { w.getString(it) })
        }
    } catch (e: Exception) {
        emptyList()
    }

    fun lists(list: List<CustomList>): String = JSONArray().apply {
        list.forEach { c ->
            put(JSONObject().put("id", c.id).put("name", c.name).put("w", JSONArray().apply { c.words.forEach { put(it) } }))
        }
    }.toString()

    fun history(json: String?): List<Played> = try {
        val a = JSONArray(json ?: "[]")
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            val imps = o.optJSONArray("imps") ?: JSONArray()
            Played(
                o.getLong("d"), o.getString("word"), o.optString("cat"), o.optString("mode", "classic"),
                o.optInt("n"), (0 until imps.length()).map { imps.getString(it) }, o.optString("win", "crew"), o.optInt("secs"),
            )
        }
    } catch (e: Exception) {
        emptyList()
    }

    fun history(list: List<Played>): String = JSONArray().apply {
        list.forEach { h ->
            put(
                JSONObject().put("d", h.at).put("word", h.word).put("cat", h.category).put("mode", h.mode).put("n", h.players)
                    .put("imps", JSONArray().apply { h.impostors.forEach { put(it) } }).put("win", h.win).put("secs", h.seconds)
            )
        }
    }.toString()

    fun scores(json: String?): Map<String, Int> = try {
        val o = JSONObject(json ?: "{}")
        o.keys().asSequence().associateWith { o.optInt(it) }
    } catch (e: Exception) {
        emptyMap()
    }

    fun scores(map: Map<String, Int>): String = JSONObject().apply { map.forEach { (k, v) -> put(k, v) } }.toString()
}

class Store(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("bluffsy", Context.MODE_PRIVATE)

    private fun str(k: String, d: String) = sp.getString(k, d) ?: d
    private fun put(k: String, v: String) = sp.edit().putString(k, v).apply()

    var theme: String get() = str("theme", "auto"); set(v) = put("theme", v)
    var textScale: Float get() = sp.getFloat("text_scale", 1f); set(v) = sp.edit().putFloat("text_scale", v).apply()
    var sound: Boolean get() = sp.getBoolean("sound", true); set(v) = sp.edit().putBoolean("sound", v).apply()
    var vibration: Boolean get() = sp.getBoolean("vibration", true); set(v) = sp.edit().putBoolean("vibration", v).apply()
    var nudge: Boolean get() = sp.getBoolean("nudge", false); set(v) = sp.edit().putBoolean("nudge", v).apply()
    /** We offer the evening nudge once, after the first finished round. */
    var nudgeOffered: Boolean get() = sp.getBoolean("nudge_offered", false); set(v) = sp.edit().putBoolean("nudge_offered", v).apply()

    var mode: String get() = str("mode", Mode.CLASSIC.id); set(v) = put("mode", v)
    var diff: String get() = str("diff", Diff.MEDIUM.id); set(v) = put("diff", v)
    var clue: Boolean get() = sp.getBoolean("clue", true); set(v) = sp.edit().putBoolean("clue", v).apply()
    var impostors: Int get() = sp.getInt("impostors", 1); set(v) = sp.edit().putInt("impostors", v).apply()
    var seconds: Int get() = sp.getInt("seconds", 180); set(v) = sp.edit().putInt("seconds", v).apply()
    var cats: List<String>
        get() = Codec.strings(sp.getString("cats", null)).ifEmpty { if (sp.contains("cats")) emptyList() else listOf("food", "home", "cricket", "fest") }
        set(v) = put("cats", Codec.strings(v))

    var players: List<String>
        get() = if (sp.contains("players")) Codec.strings(sp.getString("players", null)) else listOf("Amma", "Appa", "Priya", "Arun", "Karthik")
        set(v) = put("players", Codec.strings(v))

    var custom: List<CustomList>
        get() = if (sp.contains("custom")) Codec.lists(sp.getString("custom", null))
        else listOf(CustomList("c1", "Our family", listOf("Thatha's scooter", "Sunday biryani", "Ooty trip", "Wedding album", "Power cut")))
        set(v) = put("custom", Codec.lists(v))

    var history: List<Played> get() = Codec.history(sp.getString("history", null)); set(v) = put("history", Codec.history(v))
    var scores: Map<String, Int> get() = Codec.scores(sp.getString("scores", null)); set(v) = put("scores", Codec.scores(v))
}
