package com.example.myapplication.data.api

import android.content.Context
import com.example.myapplication.data.model.Movie
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import dagger.hilt.android.scopes.ActivityRetainedScoped

enum class Shelf { DISCOVER, SOLO, ROOM, RECOMMENDED }

internal fun recentKeys(previous: List<String>, shown: List<Movie>): List<String> =
    (previous + shown.map { it.key }).asReversed().distinct().take(200).reversed()

// Reuse the oldest suggestions only when there are too few fresh titles.
internal fun prioritize(
    candidates: List<Movie>,
    history: List<String>,
    previousScreen: Set<String>,
    cinemaLimit: Int = Int.MAX_VALUE
): List<Movie> {
    val rank = history.withIndex().associate { it.value to it.index }
    val shuffled = candidates.distinctBy { it.key }.shuffled()
    val overflow = shuffled.filter { it.inCinema && it.key !in rank && it.key !in previousScreen }
        .drop(cinemaLimit).map { it.key }.toSet()
    return shuffled.sortedBy {
        when (it.key) {
            in previousScreen -> Int.MAX_VALUE
            in overflow -> -1
            else -> rank[it.key] ?: -2
        }
    }
}

@ActivityRetainedScoped
class Rotation @Inject constructor(@ApplicationContext context: Context, library: com.example.myapplication.data.repository.LibraryRepository) {
    private val prefs = context.getSharedPreferences("suggestions_${library.suffix}", Context.MODE_PRIVATE)

    fun history(shelf: Shelf) = prefs.getString(shelf.name, null)?.split(',').orEmpty()

    @Synchronized
    fun remember(shelf: Shelf, items: List<Movie>) {
        if (items.isEmpty()) return
        val updated = recentKeys(history(shelf), items)
        prefs.edit().putString(shelf.name, updated.joinToString(",")).apply()
    }
}
