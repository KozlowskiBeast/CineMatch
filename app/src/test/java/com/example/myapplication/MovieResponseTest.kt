package com.example.myapplication

import com.example.myapplication.data.model.Movie
import com.example.myapplication.data.model.MovieResponse
import com.example.myapplication.ui.viewmodel.movieError
import kotlinx.coroutines.CancellationException
import org.junit.Assert.*
import org.junit.Test

class MovieResponseTest {
    @Test fun stopsAtLastPageAndApiLimit() {
        val response = MovieResponse(emptyList(), 2)
        assertTrue(response.hasNextPage(1))
        assertFalse(response.hasNextPage(2))
        assertFalse(response.copy(totalPages = 800).hasNextPage(500))
    }

    @Test fun overlappingPagesKeepUniqueMoviesInOrder() {
        val first = Movie(1, "A", "", null, 5.0, null)
        val second = first.copy(id = 2)
        val result = MovieResponse(listOf(first, second)).appendTo(listOf(first))
        assertEquals(listOf(first, second), result)
    }

    @Test(expected = CancellationException::class)
    fun cancelledSearchDoesNotDisplayNetworkError() {
        CancellationException().movieError()
    }
}