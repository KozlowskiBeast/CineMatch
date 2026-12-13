package com.example.myapplication

import com.example.myapplication.data.api.Browse
import com.example.myapplication.data.api.prioritize
import com.example.myapplication.data.api.recentKeys
import com.example.myapplication.data.model.MediaType
import com.example.myapplication.data.model.Movie
import com.example.myapplication.data.model.WatchProvider
import com.example.myapplication.data.model.WatchProviderCountryResult
import org.junit.Assert.*
import org.junit.Test

class PolishCatalogTest {
    private val movie = Movie(1, "Film", "Opis", "/poster", 7.5, "2024-01-01", genreIds = listOf(12))
    private val today = "2024-01-01"

    @Test fun hidesUnreleasedAdultAndIncompleteTitles() {
        val request = Browse()
        assertTrue(request.accepts(movie, today))
        listOf(
            movie.copy(releaseDate = "2024-01-02"), movie.copy(releaseDate = null),
            movie.copy(adult = true), movie.copy(overview = " "), movie.copy(posterPath = null)
        ).forEach { assertFalse(request.accepts(it, today)) }
    }

    @Test fun premieresRespectFilters() {
        val request = Browse(MediaType.MOVIE, setOf(12), 2020f..2024f, 7f..8f)
        val premiere = movie.copy(inCinema = true)
        assertTrue(request.accepts(premiere, today))
        assertFalse(request.accepts(premiere.copy(genreIds = listOf(15)), today))
        assertFalse(request.accepts(premiere.copy(voteAverage = 9.0), today))
        assertFalse(request.accepts(premiere.copy(releaseDate = "2019-12-31"), today))
    }

    @Test fun allFiveOffersAndNoDuplicatePlatforms() {
        val providers = (1..5).map { WatchProvider(it, "VOD", null) }
        val offers = WatchProviderCountryResult(
            null, providers.take(1), providers.take(2), listOf(providers[2]),
            listOf(providers[3]), listOf(providers[4])
        )
        assertEquals(providers.toSet(), offers.providers().toSet())
        assertEquals(5, offers.providers().size)
    }

    @Test fun freshThenOldestThenPreviousScreen() {
        val series = movie.copy(seriesName = "Serial")
        val second = movie.copy(id = 2)
        val third = movie.copy(id = 3)
        val items = listOf(movie, movie, series, second, third)
        assertEquals(
            listOf(series, third, second, movie),
            prioritize(items, listOf(movie.key, third.key, second.key), setOf(movie.key))
        )
    }

    @Test fun keepsOnlyLast200UniqueKeys() {
        val films = (1..201).map { movie.copy(id = it) }
        val history = recentKeys(emptyList(), films + movie)
        assertEquals(200, history.size)
        assertEquals(movie.key, history.last())
        assertFalse("movie/2" in history)
    }

    @Test fun streamingAndPremieresShareTheDeck() {
        val films = (1..40).map { movie.copy(id = it, inCinema = it <= 20) }
        val draw = prioritize(films, emptyList(), emptySet(), cinemaLimit = 4)
        assertTrue(draw.take(20).count { it.inCinema } <= 4)
        assertEquals(40, draw.distinctBy { it.key }.size)
    }
}
