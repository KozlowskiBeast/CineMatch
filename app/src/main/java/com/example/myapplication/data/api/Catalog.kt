package com.example.myapplication.data.api

import com.example.myapplication.data.model.MediaType
import com.example.myapplication.data.model.MovieResponse
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

internal suspend fun catalogPage(
    type: MediaType?,
    fetch: suspend (MediaType) -> MovieResponse
): MovieResponse = coroutineScope {
    if (type != null) return@coroutineScope fetch(type)
    val films = async { fetch(MediaType.MOVIE) }
    val series = fetch(MediaType.TV)
    films.await().interleave(series)
}

internal fun MediaType.dateFilters(years: ClosedFloatingPointRange<Float>): Map<String, String> {
    val field = if (this == MediaType.TV) "first_air_date" else "primary_release_date"
    return mapOf(
        "$field.gte" to "${years.start.toInt()}-01-01",
        "$field.lte" to "${years.endInclusive.toInt()}-12-31"
    )
}