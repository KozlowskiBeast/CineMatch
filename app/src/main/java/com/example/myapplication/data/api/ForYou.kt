package com.example.myapplication.data.api

import com.example.myapplication.data.repository.LibraryRepository
import com.example.myapplication.data.model.MediaType
import com.example.myapplication.data.model.Movie
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import javax.inject.Inject

data class Suggestion(val movie: Movie, val reason: String)

internal fun recentWeight(weight: Int, time: Long, now: Long): Int {
    val months = (now - time).coerceAtLeast(0L) / (30L * 24 * 60 * 60 * 1000)
    return (weight - months.coerceAtMost(3).toInt()).coerceAtLeast(1)
}

class ForYou @Inject constructor(
    private val library: LibraryRepository,
    private val api: TmdbApi,
    private val catalog: PolishCatalog,
    private val rotation: Rotation,
) {
    fun platforms() = library.discovery.value.ids

    private data class Seed(val id: Int, val type: MediaType, val weight: Int, val time: Long, val reason: String) {
        val key get() = "${type.path}/$id"
    }

    suspend fun load(previous: List<Movie>): List<Suggestion> = coroutineScope {
        val watched = library.getWatchedMovies().first()
        val decisions = library.getMatchedMovies().first()
        val genres = library.getFavoriteGenres().first().associate { it.id to it.name }
        val platforms = platforms()
        val watchedKeys = watched.map { "${it.type.path}/${it.id}" }.toSet()
        val ratedKeys = watched.filter { it.userRating != null }.map { "${it.type.path}/${it.id}" }.toSet()
        val rejected = decisions.filter { it.matchType == "REJECT" }.map { "${it.type.path}/${it.id}" }.toSet()
        val excluded = watchedKeys + decisions.map { "${it.type.path}/${it.id}" }
        val now = System.currentTimeMillis()
        fun weight(seed: Seed) = recentWeight(seed.weight, seed.time, now)
        val priority = compareByDescending<Seed> { weight(it) }.thenByDescending { it.time }.thenBy { it.key }
        val rated = watched.mapNotNull {
            val rating = it.userRating ?: return@mapNotNull null
            if (rating < 7f || "${it.type.path}/${it.id}" in rejected) return@mapNotNull null
            Seed(it.id, it.type, rating.toInt(), it.timestamp, "Twoja ocena · ${it.title} ($rating/10)")
        }.sortedWith(priority)
        val liked = decisions.mapNotNull {
            val superLike = it.matchType == "SUPER_LIKE"
            if (!superLike && it.matchType != "LIKE") return@mapNotNull null
            Seed(it.id, it.type, if (superLike) 12 else 6, it.timestamp,
                (if (superLike) "Superpolubienie" else "Polubienie") + " · ${it.title}")
        }.filterNot { it.key in ratedKeys }.sortedWith(priority)
        // Reserve room for both sources even when there are many high ratings.
        val seeds = (rated.take(2) + liked.take(2) + rated + liked).distinctBy { it.key }.take(4)
        val negatives = decisions.filter { it.matchType == "REJECT" && seeds.isNotEmpty() }
            .sortedByDescending { it.timestamp }.take(3).map { reject ->
                async {
                    try {
                        api.getRecommendationsForMovie(reject.id, reject.type.path).results.map { it.key }.toSet()
                    } catch (_: java.io.IOException) {
                        emptySet()
                    } catch (_: retrofit2.HttpException) {
                        emptySet()
                    }
                }
            }
        val sources = seeds.map { seed ->
            async {
                val results = try {
                    api.getRecommendationsForMovie(seed.id, seed.type.path).results
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    emptyList()
                }
                results.distinctBy { it.key }.filter { it.key !in excluded }.map { it to seed }
            }
        }.awaitAll().flatten().groupBy { it.first.key }
        val recent = rotation.history(Shelf.RECOMMENDED).toSet()
        val last = previous.map { it.key }.toSet()
        fun favorite(movie: Movie) = movie.genreIds.orEmpty().firstNotNullOfOrNull { genres[it] }
        val today = todayInPoland()
        val candidates = sources.values.map { it.first().first }.filter { Browse().accepts(it, today) }
        fun reasons(movie: Movie) = sources.getValue(movie.key).map { it.second }
        val similarToReject = negatives.awaitAll().flatten().toSet()
        val ranked = rankSuggestions(candidates, last, recent, similarToReject) { movie ->
            reasons(movie).sumOf { weight(it) } + (if (favorite(movie) != null) 8 else 0)
        }
        val verified = mutableListOf<Movie>()
        for (page in spreadGenres(ranked.take(40)).chunked(8)) {
            val available = try {
                catalog.verify(page, platforms)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e !is java.io.IOException && e !is retrofit2.HttpException) throw e
                continue
            }
            verified += available.take(20 - verified.size)
            if (verified.size == 20) break
        }
        val results = verified.map { movie ->
            val reason = reasons(movie).maxBy { weight(it) }.reason
            Suggestion(movie, listOfNotNull(favorite(movie), reason).joinToString(" · "))
        }.toMutableList()
        rotation.remember(Shelf.RECOMMENDED, verified)

        suspend fun supplement(ids: Set<Int>) {
            if (results.size >= 20) return
            val batch = try {
                catalog.load(Browse(platforms = platforms, anyGenres = ids), Shelf.RECOMMENDED,
                    previous, excluded = excluded + results.map { it.movie.key }, size = 20 - results.size)
            } catch (e: java.io.IOException) {
                if (results.isEmpty()) throw e else return
            } catch (e: retrofit2.HttpException) {
                if (results.isEmpty()) throw e else return
            }
            results += batch.items.map { movie ->
                val reason = favorite(movie)?.let { "Ulubiony gatunek · $it" }
                    ?: when {
                        movie.inCinema -> "Teraz w polskich kinach"
                        platforms.isNotEmpty() -> "Dostępne na Twoich platformach"
                        else -> "Popularne · VOD w Polsce"
                    }
                Suggestion(movie, reason)
            }
        }
        if (genres.isNotEmpty()) supplement(genres.keys)
        if (results.size < 20) supplement(emptySet())
        results.distinctBy { it.movie.key }.sortedBy { it.movie.key in last }
    }
}
