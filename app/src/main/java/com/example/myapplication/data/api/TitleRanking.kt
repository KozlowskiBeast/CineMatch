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
    score: (Movie) -> Int
): List<Movie> = candidates.distinctBy { it.key }.sortedWith(
    compareBy<Movie> { it.key in previous }
        .thenByDescending { score(it) - if (it.key in recent) 10 else 0 }
        .thenByDescending { it.voteAverage }
        .thenBy { it.key }
)
