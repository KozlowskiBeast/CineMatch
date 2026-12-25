package com.example.myapplication

import com.example.myapplication.data.api.*
import com.example.myapplication.data.model.Movie
import org.junit.Assert.*
import org.junit.Test

class TitleRankingTest {
    private val a = Movie(5, "Tytuł", "Opis", "/a", 9.0, "2020-03-05", genreIds = listOf(12))
    private val b = a.copy(id = 6, voteAverage = 7.0, releaseDate = "2024-05-01")

    @Test fun negativeSignalLowersPriorityWithoutRemovingTitle() {
        val result = rankSuggestions(listOf(a,b), emptySet(), emptySet(), setOf(a.key)) { 8 }
        assertEquals(listOf(b,a), result)
    }

    @Test fun breaksLongGenreRunsWithoutDroppingTitles() {
        val c = a.copy(id = 7)
        val d = a.copy(id = 8, genreIds = listOf(18))
        assertEquals(listOf(a,b,d,c), spreadGenres(listOf(a,b,c,d)))
        assertEquals(listOf(a,b,c), spreadGenres(listOf(a,b,c)))
    }

    @Test fun keepsTypeWhenDeduplicating() {
        val series = a.copy(seriesName = "Serial")
        assertEquals(listOf(a, series, b), Discovery.TOP.orderTitles(listOf(b, a, series, a)))
    }

    @Test fun newestFirstEvenWhenRatingIsLower() {
        assertEquals(listOf(b, a), Discovery.NEW.orderTitles(listOf(a, b, b)))
    }

    @Test fun prefersNewSuggestionsThenEvidenceThenRating() {
        fun rank(previous: Set<String>, recent: Set<String>) =
            rankSuggestions(listOf(b,a,b), previous, recent) { if (it == a) 9 else 7 }
        assertEquals(b, rank(setOf(a.key), emptySet()).first())
        assertEquals(b, rank(emptySet(), setOf(a.key)).first())
        assertEquals(a, rankSuggestions(listOf(b,a), emptySet(), emptySet()) { 8 }.first())
        assertEquals(listOf(b,a), rankSuggestions(listOf(a,b), emptySet(), emptySet()) { if(it == b) 15 else 2 })
    }

    @Test fun titleSearchRespectsYearGenreAndRating() {
        val filters = Browse(query = "Tytuł", genres = setOf(12), years = 2019f..2021f, ratings = 8f..10f)
        fun accepts(movie: Movie) = filters.accepts(movie, "2025-01-01")
        assertTrue(accepts(a))
        assertFalse(accepts(a.copy(genreIds = listOf(18))))
        assertFalse(accepts(a.copy(voteAverage = 7.9)))
        assertFalse(accepts(a.copy(releaseDate = "2022-05-01")))
    }
}
