package com.example.myapplication.data.api

import com.example.myapplication.data.model.GenreResponse
import com.example.myapplication.data.model.MovieResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApi {

    @GET("genre/movie/list")
    suspend fun getGenres(
        @Query("language") language: String = "pl-PL"
    ): GenreResponse

    @GET("movie/popular")
    suspend fun getPopularMovies(
        @Query("language") language: String = "pl-PL",
        @Query("page") page: Int = 1
    ): MovieResponse

    @GET("discover/movie")
    suspend fun getMoviesByGenres(
        @Query("with_genres") genreIds: String,
        @Query("language") language: String = "pl-PL",
        @Query("page") page: Int = 1
    ): MovieResponse

    @GET("movie/{movie_id}/recommendations")
    suspend fun getRecommendationsForMovie(
        @Path("movie_id") movieId: Int,
        @Query("language") language: String = "pl-PL",
        @Query("page") page: Int = 1
    ): MovieResponse
}
