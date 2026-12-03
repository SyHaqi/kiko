package com.kiko.tracker.data.api

import android.content.Context
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.WeekFields

// One card of Home's "Trending Genres" row: a genre (or theme) name, how many anime of it are airing right now,
// and a handful of cover candidates (its most trending airing titles) that the card rotates through by day.
data class GenreTrend(val name: String, val isTheme: Boolean, val airingCount: Int, val covers: List<String>)

// The whole row as of one calendar week. [weekKey] is what decides whether it is stale.
data class GenreTrendSnapshot(val weekKey: String, val entries: List<GenreTrend>)

object HomeGenreTrends {
    private const val GENRES = 10
    private const val THEMES = 5
    private const val COVERS_PER_GENRE = 6

    // ISO week (Monday start). The snapshot is refreshed once per week; the adult flag is part of the key so
    // flipping the NSFW setting rebuilds the row instead of reusing covers that were picked under the other one.
    fun weekKey(includeAdult: Boolean, date: LocalDate = LocalDate.now()): String {
        val wf = WeekFields.ISO
        return "${date.get(wf.weekBasedYear())}-W${date.get(wf.weekOfWeekBasedYear())}" + if (includeAdult) "-a" else ""
    }

    // Fetches what is airing (MAL) and what is trending (AniList) and ranks genres by it. Null when MAL gave
    // nothing usable. AniList failing only costs the "trending" part: the ranking then falls back to members.
    suspend fun fetch(context: Context, includeAdult: Boolean): GenreTrendSnapshot? = coroutineScope {
        val rowsJob = async { runCatching { MalApi(context).airingGenreRows() }.getOrNull() }
        val trendJob = async { runCatching { AniListApi().trendingMalIds() }.getOrDefault(emptyList()) }
        val rows = rowsJob.await() ?: return@coroutineScope null
        val entries = build(rows, trendJob.await(), includeAdult)
        if (entries.isEmpty()) null else GenreTrendSnapshot(weekKey(includeAdult), entries)
    }

    // Score of a show = how high AniList ranks it by trending (first = highest). Shows AniList doesn't list
    // get 0, with a small members-based nudge so ties break sensibly. If AniList gave nothing at all, members
    // alone drive the ranking.
    internal fun build(rows: List<AiringGenreRow>, trendingIds: List<Int>, includeAdult: Boolean): List<GenreTrend> {
        val shows = rows.filter { includeAdult || !it.adult }
        if (shows.isEmpty()) return emptyList()
        val maxMembers = shows.maxOf { it.members }.coerceAtLeast(1).toDouble()
        val position = trendingIds.withIndex().associate { it.value to it.index }
        fun weight(r: AiringGenreRow): Double {
            val members = r.members / maxMembers
            if (position.isEmpty()) return members * 50.0
            val pos = position[r.id] ?: return members * 0.5
            return (trendingIds.size - pos).toDouble() + members * 0.5
        }
        fun rank(tagsOf: (AiringGenreRow) -> List<String>, isTheme: Boolean, limit: Int): List<GenreTrend> {
            val byTag = LinkedHashMap<String, MutableList<AiringGenreRow>>()
            shows.forEach { r -> tagsOf(r).distinct().forEach { byTag.getOrPut(it) { mutableListOf() }.add(r) } }
            return byTag.entries
                .map { (tag, list) -> Triple(tag, list, list.sumOf { weight(it) }) }
                .sortedWith(compareByDescending<Triple<String, MutableList<AiringGenreRow>, Double>> { it.third }.thenByDescending { it.second.size })
                .take(limit)
                .map { (tag, list, _) ->
                    val covers = list.sortedByDescending { weight(it) }.map { it.cover }.filter { it.isNotBlank() }.distinct().take(COVERS_PER_GENRE)
                    GenreTrend(tag, isTheme, list.size, covers)
                }
        }
        return rank({ it.genres }, false, GENRES) + rank({ it.themes }, true, THEMES)
    }

    // One cover per card for the given day (days since epoch): every card steps to its next candidate each
    // day, offset by its position so neighbours don't move in lockstep, and a cover another card already
    // took today is skipped so the row never shows the same poster twice.
    fun pickCovers(entries: List<GenreTrend>, epochDay: Long): Map<String, String> {
        val used = HashSet<String>()
        val out = LinkedHashMap<String, String>()
        entries.forEachIndexed { i, e ->
            if (e.covers.isEmpty()) return@forEachIndexed
            val n = e.covers.size
            val start = Math.floorMod(epochDay + i, n.toLong()).toInt()
            val pick = (0 until n).map { e.covers[(start + it) % n] }.firstOrNull { it !in used } ?: e.covers[start]
            used += pick
            out[e.name] = pick
        }
        return out
    }

    fun encode(s: GenreTrendSnapshot): String = JSONObject().apply {
        put("week", s.weekKey)
        put("entries", JSONArray().apply {
            s.entries.forEach { e ->
                put(JSONObject().put("n", e.name).put("t", e.isTheme).put("c", e.airingCount).put("v", JSONArray(e.covers)))
            }
        })
    }.toString()

    fun decode(raw: String): GenreTrendSnapshot? = runCatching {
        val o = JSONObject(raw)
        val arr = o.getJSONArray("entries")
        val entries = (0 until arr.length()).map { i ->
            val e = arr.getJSONObject(i)
            val v = e.optJSONArray("v")
            GenreTrend(e.getString("n"), e.optBoolean("t"), e.optInt("c"), (0 until (v?.length() ?: 0)).map { v!!.getString(it) })
        }
        if (entries.isEmpty()) null else GenreTrendSnapshot(o.getString("week"), entries)
    }.getOrNull()
}