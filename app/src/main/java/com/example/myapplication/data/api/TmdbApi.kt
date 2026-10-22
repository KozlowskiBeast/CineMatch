package com.example.myapplication.data.api

import com.example.myapplication.data.model.GenreResponse
import com.example.myapplication.data.model.MovieDetails
import com.example.myapplication.data.model.MovieResponse
import com.example.myapplication.data.model.WatchProviderResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApi {

    @GET("movie/{movie_id}")
    suspend fun getMovieDetails(
        @Path("movie_id") movieId: Int,
        @Query("language") language: String = "pl-PL"
    ): MovieDetails

    @GET("movie/{movie_id}/watch/providers")
    suspend fun getWatchProviders(
        @Path("movie_id") movieId: Int
    ): WatchProviderResponse

    @GET("genre/movie/list")
    suspend fun getGenres(
        @Query("language") language: String = "pl-PL"
    ): GenreResponse

    @GET("movie/popular")
    suspend fun getPopularMovies(
        @Query("language") language: String = "pl-PL",
        @Query("page") page: Int = 1
    ): MovieResponse

    @GET("movie/now_playing")
    suspend fun getNowPlayingMovies(
        @Query("language") language: String = "pl-PL",
        @Query("page") page: Int = 1,
        @Query("region") region: String = "PL"
    ): MovieResponse

    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("language") language: String = "pl-PL",
        @Query("page") page: Int = 1
    ): MovieResponse

    @GET("discover/movie")
    suspend fun discoverMovies(
        @Query("with_genres") genreIds: String? = null,
        @Query("primary_release_date.gte") releaseDateGte: String? = null,
        @Query("primary_release_date.lte") releaseDateLte: String? = null,
        @Query("vote_average.gte") voteAverageGte: Float? = null,
        @Query("vote_average.lte") voteAverageLte: Float? = null,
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
