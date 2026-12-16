package com.example.myapplication

import com.example.myapplication.data.api.Browse
import com.example.myapplication.data.model.Movie
import com.example.myapplication.together.threshold
import com.example.myapplication.ui.viewmodel.movieError
import kotlinx.coroutines.CancellationException
import org.junit.Assert.*
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class FinalChecksTest {
    @Test fun majorityRoundsUpForEveryRoomSize() {
        assertEquals(listOf(2, 3, 3, 4, 5, 5, 6, 7, 7), (2..10).map { threshold(it, true) })
        for (size in 2..10) assertEquals(size, threshold(size, false))
    }

    @Test fun genrePreferencesAreAlternativesButFiltersRequireAll() {
        val movie = Movie(5, "Tytuł", "Opis", "/img", 7.0, "2024-05-01", genreIds = listOf(12))
        val ids = setOf(12, 35)
        assertTrue(Browse(anyGenres = ids).accepts(movie, "2025-01-01"))
        assertFalse(Browse(genres = ids).accepts(movie, "2025-01-01"))
        assertFalse(Browse(anyGenres = ids).accepts(movie.copy(genreIds = null), "2025-01-01"))
    }

    @Test fun networkErrorsDoNotExposeRequestDetails() {
        val timeout = SocketTimeoutException("private").movieError()
        val offline = UnknownHostException("private").movieError()
        assertNotEquals(timeout, offline)
        assertFalse("private" in timeout + offline)
    }

    @Test(expected = CancellationException::class)
    fun cancellationIsNotReportedAsNetworkFailure() {
        CancellationException().movieError()
    }
}
