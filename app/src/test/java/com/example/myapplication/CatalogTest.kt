package com.example.myapplication

import com.example.myapplication.data.api.dateFilters
import com.example.myapplication.data.model.MediaType
import com.example.myapplication.data.model.MovieDetails
import com.example.myapplication.data.model.MovieResponse
import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test

class CatalogTest {
    private val gson = Gson()

    @Test fun filmAndSeriesWithSameIdRemainSeparate() {
        val movies = gson.fromJson(
            """{"results":[{"id":7,"title":"Film A"},{"id":8,"title":"Film B"}],"total_pages":1}""",
            MovieResponse::class.java
        )
        val shows = gson.fromJson(
            """{"results":[{"id":7,"name":"Serial","first_air_date":"2022-10-12"}],"total_pages":3}""",
            MovieResponse::class.java
        )
        val mixed = movies.interleave(shows)
        assertEquals(listOf("movie/7", "tv/7", "movie/8"), mixed.appendTo(emptyList()).map { it.key })
        assertEquals("Serial · 2022", mixed.results[1].badge)
        assertEquals("Serial", mixed.results[1].title)
        assertTrue(mixed.hasNextPage(2))
        assertEquals(3, mixed.appendTo(mixed.results).size)
    }

    @Test fun seriesDetailsUseFirstAirDateAndEpisodeFields() {
        val details = gson.fromJson(
            """{"name":"Test","first_air_date":"2020-05-01","number_of_seasons":2,
                "number_of_episodes":18,"episode_run_time":[45],"status":"Ended"}""",
            MovieDetails::class.java
        )
        assertEquals("Test", details.title)
        assertEquals("2020-05-01", details.releaseDate)
        assertEquals(2, details.seasons)
        assertEquals(18, details.episodes)
        assertEquals(listOf(45), details.episodeMinutes)
        assertEquals("Ended", details.status)
    }

    @Test fun filtersUseCorrectReleaseDates() {
        val years = 2000f..2008f
        assertEquals("2000-01-01", MediaType.TV.dateFilters(years)["first_air_date.gte"])
        assertEquals("2008-12-31", MediaType.MOVIE.dateFilters(years)["primary_release_date.lte"])
    }
}