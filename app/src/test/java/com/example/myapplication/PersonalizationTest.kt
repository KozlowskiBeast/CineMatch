package com.example.myapplication

import com.example.myapplication.data.api.recentWeight
import com.example.myapplication.together.*
import com.example.myapplication.ui.viewmodel.remainingStars
import org.junit.Assert.*
import org.junit.Test

class PersonalizationTest {
    @Test fun starsResetAtMidnightInPoland() {
        for (midnight in listOf(1704063600000L, 1719784800000L)) {
            val times = listOf(midnight - 5000, midnight - 2000, midnight - 1)
            assertEquals(0, remainingStars(times, midnight - 1))
            assertEquals(3, remainingStars(times, midnight))
            assertEquals(2, remainingStars(times + midnight, midnight))
        }
    }

    @Test fun olderLikesKeepSomeInfluence() {
        val month = 2592000000L
        assertEquals(6, recentWeight(6, 0, month - 1))
        assertEquals(5, recentWeight(6, 0, month))
        assertEquals(3, recentWeight(6, 0, month * 12))
    }

    @Test fun groupChoosesUnionOrIntersection() {
        val genres = setOf(12, 16)
        val filters = MatchFilters(genres, setOf(8))
        val strict = filters.request(Choice.BOTH, 7)
        val mixed = filters.copy(anyGenre = true).request(Choice.BOTH, 7)
        assertEquals(genres, strict.genres)
        assertTrue(strict.anyGenres.isEmpty())
        assertEquals(genres, mixed.anyGenres)
        assertTrue(mixed.genres.isEmpty())
        assertEquals(strict.platforms, mixed.platforms)
        assertEquals(strict.ratings, mixed.ratings)
    }
}
