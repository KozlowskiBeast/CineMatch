package com.example.myapplication.data.api

import com.example.myapplication.data.repository.LibraryRepository
import com.example.myapplication.data.model.MediaType
import com.example.myapplication.data.model.Movie
import com.example.myapplication.data.model.WatchProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import dagger.hilt.android.scopes.ActivityRetainedScoped

enum class Discovery(val label: String) {
    POPULAR("Popularne"), TOP("Najlepiej oceniane"), NEW("Najnowsze")
}

data class Browse(
    val type: MediaType? = null,
    val genres: Set<Int> = emptySet(),
    val years: ClosedFloatingPointRange<Float>? = null,
    val ratings: ClosedFloatingPointRange<Float> = 0f..10f,
    val current: Boolean = false,
    val query: String = "",
    val platforms: Set<Int> = emptySet(),
    val discovery: Discovery = Discovery.POPULAR,
    val anyGenres: Set<Int> = emptySet()
) {
    fun accepts(movie: Movie, today: String): Boolean {
        val date = movie.releaseDate ?: return false
        return (type == null || movie.type == type) && !movie.adult &&
            movie.title.isNotBlank() && !movie.overview.isNullOrBlank() && !movie.posterPath.isNullOrBlank() &&
            date.length == 10 && date <= today && movie.voteAverage.toFloat() in ratings &&
            (years == null || date.take(4).toFloatOrNull()?.let { it in years } == true) &&
            movie.genreIds.orEmpty().containsAll(genres) &&
            (anyGenres.isEmpty() || movie.genreIds.orEmpty().any { it in anyGenres })
    }
}

data class CatalogBatch(
    val items: List<Movie>,
    val pages: List<Int> = emptyList(),
    val reserve: List<Movie> = emptyList()
) {
    val hasMore get() = pages.isNotEmpty() || reserve.isNotEmpty()
}

internal fun todayInPoland() = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
    timeZone = TimeZone.getTimeZone("Europe/Warsaw")
}.format(Date())

@ActivityRetainedScoped
class PolishCatalog @Inject constructor(
    private val api: TmdbApi,
    private val library: LibraryRepository,
    private val rotation: Rotation
) {
    private val cinemaLock = Mutex()
    private var cinemas = emptyList<Movie>()
    private var cinemaUntil = 0L
    private val slots = Semaphore(4)
    private data class Cached(val until: Long, val providers: List<WatchProvider>)
    private val cache = LinkedHashMap<String, Cached>()

    suspend fun providers(type: MediaType, id: Int): List<WatchProvider> = slots.withPermit {
        val key = "${type.path}/$id"
        val hit = synchronized(cache) { cache[key] }
        if (hit != null && hit.until > System.currentTimeMillis()) return@withPermit hit.providers
        val providers = api.getWatchProviders(id, type.path).results?.get("PL")?.providers().orEmpty()
        synchronized(cache) {
            cache[key] = Cached(System.currentTimeMillis() + 30 * 60_000L, providers)
            if (cache.size > 500) cache.remove(cache.keys.first())
        }
        providers
    }

    private suspend fun cinema(): List<Movie> = cinemaLock.withLock {
        if (System.currentTimeMillis() < cinemaUntil) return@withLock cinemas
        val first = api.getNowPlayingMovies()
        val all = first.results.toMutableList()
        for (page in 2..first.totalPages.coerceAtMost(500)) {
            all += api.getNowPlayingMovies(page = page).results
        }
        cinemas = all.distinctBy { it.key }.map { it.copy(inCinema = true) }
        cinemaUntil = System.currentTimeMillis() + 30 * 60_000L
        cinemas
    }

    private suspend fun optionalCinema() = try {
        cinema()
    } catch (e: CancellationException) {
        throw e
    } catch (_: java.io.IOException) {
        emptyList<Movie>()
    } catch (_: retrofit2.HttpException) {
        emptyList<Movie>()
    }

    suspend fun inCinema(id: Int) = optionalCinema().any { it.id == id }

    private suspend fun watched() = library.getWatchedMovies().first().map { "${it.type.path}/${it.id}" }.toSet()

    // Search, on-air and recommendation endpoints lack the Polish VOD filters.
    suspend fun verify(candidates: List<Movie>, platforms: Set<Int> = emptySet()): List<Movie> = coroutineScope {
        val today = todayInPoland()
        val eligible = candidates.distinctBy { it.key }.filter { Browse().accepts(it, today) }
        val playing = if (platforms.isEmpty() && eligible.any { it.type == MediaType.MOVIE }) optionalCinema().map { it.key }.toSet() else emptySet()
        var failure: Exception? = null
        val available = eligible.map { movie ->
            async {
                try {
                    when {
                        movie.key in playing -> movie.copy(inCinema = true)
                        providers(movie.type, movie.id).any { platforms.isEmpty() || it.providerId in platforms } -> movie
                        else -> null
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    synchronized(cache) { failure = e }
                    null
                }
            }
        }.awaitAll().filterNotNull()
        if (available.isEmpty()) failure?.let { throw it }
        available
    }

    private suspend fun vod(request: Browse, page: Int, today: String) = catalogPage(request.type) { type ->
        val dates = request.years?.let { type.dateFilters(it) }.orEmpty().toMutableMap()
        val end = if (type == MediaType.TV) "first_air_date.lte" else "primary_release_date.lte"
        dates[end] = minOf(dates[end] ?: today, today)
        val defaults = request.ratings == 0f..10f && request.genres.isEmpty() && request.years == null
        api.discoverMovies(
            type.path, dates,
            providers = request.platforms.takeIf { it.isNotEmpty() }?.joinToString("|"),
            order = when (request.discovery) {
                Discovery.TOP -> "vote_average.desc"
                Discovery.NEW -> if (type == MediaType.TV) "first_air_date.desc" else "primary_release_date.desc"
                Discovery.POPULAR -> null
            },
            genreIds = request.anyGenres.takeIf { it.isNotEmpty() }?.joinToString("|")
                ?: request.genres.takeIf { it.isNotEmpty() }?.joinToString(","),
            voteAverageGte = if (defaults) 5f else request.ratings.start,
            voteAverageLte = request.ratings.endInclusive,
            votes = if (request.discovery == Discovery.TOP) 200 else if (defaults) 50 else null,
            page = page
        )
    }

    suspend fun load(
        request: Browse,
        shelf: Shelf,
        previous: List<Movie> = emptyList(),
        cursor: CatalogBatch? = null,
        excluded: Set<String> = emptySet(),
        size: Int = 20
    ): CatalogBatch {
        val today = todayInPoland()
        val search = request.query.isNotBlank()
        val rejected = if (!search && shelf == Shelf.DISCOVER) {
            library.getMatchedMovies().first().filter { it.matchType == "REJECT" }
                .map { "${it.type.path}/${it.id}" }.toSet()
        } else emptySet()
        val skip = excluded + rejected + (if (search) emptySet() else watched()) +
            (if (cursor == null) emptySet() else previous.map { it.key })
        val recent = rotation.history(shelf)
        val last = previous.map { it.key }.toSet()
        val pool = cursor?.reserve.orEmpty().filterNot { it.key in skip }.toMutableList()
        val pages = cursor?.pages?.toMutableList() ?: mutableListOf(1)
        val onlyCinema = !search && request.current && request.type == MediaType.MOVIE
        if (cursor == null && !search && request.type != MediaType.TV &&
            (onlyCinema || (request.platforms.isEmpty() && request.discovery == Discovery.POPULAR))) {
            val playing = if (onlyCinema) cinema() else optionalCinema()
            val eligible = playing.filter { request.accepts(it, today) && it.key !in skip }
            pool += if (request.platforms.isEmpty()) eligible else verify(eligible, request.platforms)
            if (onlyCinema) pages.clear()
        }
        var attempts = 0
        while (pages.isNotEmpty() && attempts < 4) {
            if (attempts > 0 || cursor != null) {
                val fresh = pool.distinctBy { it.key }.count {
                    !it.inCinema && it.key !in recent && it.key !in last
                }
                if (fresh >= size || ((search || request.current) && pool.isNotEmpty())) break
            }
            val page = pages.removeAt(0)
            attempts++
            val response = when {
                search -> catalogPage(request.type) { api.searchMovies(it.path, request.query, page = page) }
                request.current -> api.onTheAir(page)
                else -> vod(request, page, today)
            }
            if (cursor == null && page == 1) {
                val rest = (2..minOf(response.totalPages, 500)).toList()
                pages += if (search || request.current || request.discovery != Discovery.POPULAR) rest else rest.chunked(40).flatMap { it.shuffled() }
            }
            val valid = response.results.filter { it.key !in skip && request.accepts(it, today) }
            pool += if (search || request.current) verify(valid, request.platforms) else valid
            if ((search || request.current) && pool.isNotEmpty()) break
        }
        val sorted = when {
            search -> pool.distinctBy { it.key }
            request.current -> prioritize(pool, recent, last)
            request.discovery != Discovery.POPULAR -> request.discovery.orderTitles(pool)
            else -> prioritize(pool, recent, last, cinemaLimit = maxOf(1, size / 5))
        }
        val items = sorted.take(size)
        if (!search) rotation.remember(shelf, items)
        return CatalogBatch(items, pages, sorted.drop(size))
    }
}
