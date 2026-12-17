package com.example.myapplication

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapplication.data.api.*
import com.example.myapplication.data.local.MovieDatabase
import com.example.myapplication.data.local.entity.*
import com.example.myapplication.data.model.*
import com.example.myapplication.data.repository.DiscoveryPrefs
import com.example.myapplication.data.repository.LibraryRepository
import com.example.myapplication.di.NetworkModule
import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import com.example.myapplication.data.model.MediaType

class CatalogFlowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val film = Movie(5, "Kontakt", "Opis", "/poster", 8.0, "1997-07-11", genreIds = listOf(878))
    private fun decision(id: Int, reaction: String) = MatchedMovieEntity(id, "Film $id", null, 8.0, reaction)
    private fun api(client: OkHttpClient) = NetworkModule.provideTmdbApi(NetworkModule.provideRetrofit(client))

    private fun scenario(client: OkHttpClient, test: suspend (LibraryRepository, PolishCatalog, ForYou) -> Unit) {
        val db = Room.inMemoryDatabaseBuilder(instrumentation.targetContext, MovieDatabase::class.java).build()
        try {
            val library = LibraryRepository(db.movieDao())
            val rotation = Rotation(instrumentation.context, library)
            val api = api(client)
            val catalog = PolishCatalog(api, library, rotation)
            runBlocking { test(library, catalog, ForYou(library, api, catalog, rotation)) }
        } finally { db.close() }
    }

    private fun fixture(failSupplement: Boolean = false) = OkHttpClient.Builder().addInterceptor { chain ->
        val url = chain.request().url
        val path = url.encodedPath
        val data: Any = when {
            path.endsWith("/watch/providers") -> {
                val id = path.split('/')[2].toInt()
                val provider = WatchProvider(if (id == 8) 2 else 1, "VOD", null)
                WatchProviderResponse(id, mapOf("PL" to WatchProviderCountryResult(null, listOf(provider), null, null)))
            }
            path.startsWith("/search/") -> if (url.queryParameter("page") == "1") {
                MovieResponse(listOf(film.copy(id = 9, voteAverage = 3.0)), 2)
            } else MovieResponse(listOf(film, film.copy(id = 8), film.copy(id = 7, genreIds = listOf(18))), 2)
            path.endsWith("/recommendations") -> MovieResponse(listOf(film, film, film.copy(id = 6),
                film.copy(id = 7), film.copy(id = 8), film.copy(id = 9, adult = true)))
            path.startsWith("/discover/") && failSupplement -> throw java.io.IOException("Test")
            path.startsWith("/discover/") -> MovieResponse(listOf(film, film.copy(id = 6), film.copy(id = 7)))
            else -> error(path)
        }
        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
            .body(Gson().toJson(data).toResponseBody("application/json".toMediaType())).build()
    }.build()

    @Test fun filtersAcrossPagesAndExplicitSearch() = scenario(fixture()) { library, catalog, _ ->
        library.insertMatchedMovie(decision(5, "REJECT"))
        val filter = Browse(MediaType.MOVIE, setOf(878), 1997f..1997f, 7f..10f, platforms = setOf(1))
        assertFalse(catalog.load(filter, Shelf.DISCOVER).items.any { it.id == 5 })
        val found = catalog.load(filter.copy(query = "Kontakt"), Shelf.DISCOVER)
        assertEquals(listOf(5), found.items.map { it.id })
        assertFalse(found.hasMore)
    }

    @Test fun retainsVerifiedResultsWhenSupplementFails() = scenario(fixture(true)) { library, _, forYou ->
        library.discovery.value = DiscoveryPrefs(setOf(1))
        library.markWatched(WatchedMovieEntity(6, "Oceniony", "", null, 9.0, null, 9f))
        library.insertMatchedMovie(decision(7, "REJECT"))
        library.replaceFavoriteGenres(listOf(FavoriteGenreEntity(878, "Science fiction")))
        val result = forYou.load(emptyList())
        assertEquals(listOf(5), result.map { it.movie.id })
        assertTrue(result.single().reason.contains("Science fiction"))
        assertTrue(result.single().reason.contains("Oceniony"))
    }

    @Test fun livePolishCatalog() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveCatalog") == "true")
        scenario(NetworkModule.provideOkHttpClient()) { library, catalog, forYou ->
            val ids = catalog.providers(MediaType.MOVIE, 157336).map { it.providerId }.toSet()
            assertTrue(ids.isNotEmpty())
            val request = Browse(MediaType.MOVIE, setOf(878), 2014f..2014f, 7f..10f,
                query = "Interstellar", platforms = ids)
            val found = catalog.load(request, Shelf.DISCOVER).items
            assertTrue(found.any { it.id == 157336 })
            assertTrue(found.all { request.accepts(it, todayInPoland()) })
            assertTrue(catalog.load(request.copy(years = 2000f..2001f), Shelf.DISCOVER).items.isEmpty())
            library.discovery.value = DiscoveryPrefs(ids)
            library.insertMatchedMovie(decision(157336, "SUPER_LIKE"))
            library.insertMatchedMovie(decision(27205, "REJECT"))
            val recommendations = forYou.load(emptyList())
            assertTrue(recommendations.any { it.reason.contains("Superpolubienie") })
            assertTrue(recommendations.none { it.movie.key in setOf("movie/157336", "movie/27205") })
            assertEquals(recommendations.size, recommendations.distinctBy { it.movie.key }.size)
            for ((movie, reason) in recommendations) {
                assertTrue(reason.isNotBlank())
                assertTrue(catalog.providers(movie.type, movie.id).any { it.providerId in ids })
            }
        }
    }
}
