package com.example.myapplication.data.repository

import com.example.myapplication.data.local.entity.*
import com.example.myapplication.data.model.MediaType

internal typealias Fields = Map<String, Any?>

internal fun key(type: MediaType, id: Int) = "${type.path}_$id"
private fun base(type: MediaType, id: Int, title: String, poster: String?) =
    mapOf("type" to type.path, "id" to id, "title" to title, "poster" to poster)
internal fun WatchlistEntity.fields() = base(type,id,title,posterPath) +
    mapOf("savedAt" to addedAt, "year" to year)
internal fun MatchedMovieEntity.fields() = base(type,id,title,posterPath) +
    mapOf("reaction" to matchType, "reactedAt" to timestamp, "average" to voteAverage)
internal fun WatchedMovieEntity.fields() = base(type,id,title,posterPath) +
    mapOf("watchedAt" to timestamp, "rating" to userRating, "overview" to overview,
        "release" to releaseDate, "average" to voteAverage)

internal class LibraryItem(val data: Fields) {
    val type = MediaType.entries.first { it.path == data["type"] }
    val id = (data.getValue("id") as Number).toInt()
    val key = key(type,id)
    private val title = data["title"] as String
    private val poster = data["poster"] as? String
    private val average = (data["average"] as? Number)?.toDouble() ?: 0.0
    private fun time(field: String) = (data[field] as? Number)?.toLong()
    val watched = time("watchedAt")?.let {
        WatchedMovieEntity(id,title,data["overview"] as? String ?: "",poster,average,
            data["release"] as? String,(data["rating"] as? Number)?.toFloat(),it,type)
    }
    val decision = (data["reaction"] as? String)?.let {
        MatchedMovieEntity(id,title,poster,average,it,time("reactedAt") ?: 0L,type)
    }
    val saved = time("savedAt")?.let { WatchlistEntity(type,id,title,poster,data["year"] as? String,it) }
}

// A null field is an explicit removal on the target account, not missing data.
internal fun missingFields(existing: Fields, incoming: Fields): Fields {
    val result = incoming.filterKeys { it !in existing }.toMutableMap()
    if ("watchedAt" in existing) result.keys.removeAll(setOf("rating","overview","release","savedAt","year"))
    if ("reaction" in existing) result.remove("reactedAt")
    return result
}

internal fun mergeLocal(watched: List<WatchedMovieEntity>, matches: List<MatchedMovieEntity>,
                        saved: List<WatchlistEntity>): Map<String,Fields> {
    val all = mutableMapOf<String, Fields>()
    fun add(k: String, fields: Fields) { all[k] = all[k].orEmpty() + fields }
    saved.forEach { add(key(it.type,it.id),it.fields()) }
    matches.forEach { add(key(it.type,it.id),it.fields()) }
    watched.forEach { add(key(it.type,it.id),it.fields()) }
    return all
}
