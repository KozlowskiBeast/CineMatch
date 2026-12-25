package com.example.myapplication.data.api

import com.example.myapplication.data.model.Movie

internal fun Discovery.orderTitles(items: List<Movie>): List<Movie> {
    val unique = items.distinctBy { it.key }
    return when (this) {
        Discovery.TOP -> unique.sortedByDescending { it.voteAverage }
        Discovery.NEW -> unique.sortedByDescending { it.releaseDate }
        Discovery.POPULAR -> unique
    }
}

// Use the previous screen as a fallback. Recent titles can still win on strong evidence.
internal fun rankSuggestions(
    candidates: List<Movie>,
    previous: Set<String>,
    recent: Set<String>,
    similarToReject: Set<String> = emptySet(),
    score: (Movie) -> Int
): List<Movie> = candidates.distinctBy { it.key }.sortedWith(
    compareBy<Movie> { it.key in previous }
        .thenByDescending { score(it) - (if (it.key in recent) 10 else 0) - (if (it.key in similarToReject) 5 else 0) }
        .thenByDescending { it.voteAverage }
        .thenBy { it.key }
)

// Only look a few places ahead, so a weak match cannot jump the entire queue.
internal fun spreadGenres(ranked: List<Movie>): List<Movie> {
    val result = ranked.toMutableList()
    fun genre(i: Int) = result[i].genreIds?.firstOrNull()
    for (i in 2 until result.size) {
        val repeated = genre(i) ?: continue
        if (genre(i - 1) != repeated || genre(i - 2) != repeated) continue
        val other = (i + 1 until minOf(i + 5, result.size)).firstOrNull {
            genre(it) != null && genre(it) != repeated
        } ?: continue
        result.add(i, result.removeAt(other))
    }
    return result
}
