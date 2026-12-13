package com.example.myapplication.data.api

import com.example.myapplication.data.model.GenreResponse
import com.example.myapplication.data.model.MovieDetails
import com.example.myapplication.data.model.MovieResponse
import com.example.myapplication.data.model.WatchProviderResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.QueryMap
import retrofit2.http.Query

interface TmdbApi {

    @GET("{type}/{movie_id}")
    suspend fun getMovieDetails(
        @Path("movie_id") movieId: Int,
        @Path("type") type: String = "movie",
        @Query("language") language: String = "pl-PL"
    ): MovieDetails

    @GET("{type}/{movie_id}/watch/providers")
    suspend fun getWatchProviders(
        @Path("movie_id") movieId: Int,
        @Path("type") type: String = "movie"
    ): WatchProviderResponse

    @GET("genre/{type}/list")
    suspend fun getGenres(
        @Path("type") type: String = "movie",
        @Query("language") language: String = "pl-PL"
    ): GenreResponse

    @GET("{type}/popular")
    suspend fun getPopularMovies(
        @Path("type") type: String = "movie",
        @Query("language") language: String = "pl-PL",
        @Query("page") page: Int = 1
    ): MovieResponse

    @GET("tv/on_the_air")
    suspend fun onTheAir(
        @Query("page") page: Int,
        @Query("language") language: String = "pl-PL",
        @Query("timezone") timezone: String = "Europe/Warsaw"
    ): MovieResponse

    @GET("movie/now_playing")
    suspend fun getNowPlayingMovies(
        @Query("language") language: String = "pl-PL",
        @Query("page") page: Int = 1,
        @Query("region") region: String = "PL"
    ): MovieResponse

    @GET("search/{type}")
    suspend fun searchMovies(
        @Path("type") type: String = "movie",
        @Query("query") query: String,
        @Query("language") language: String = "pl-PL",
        @Query("page") page: Int = 1
    ): MovieResponse

    @GET("watch/providers/{type}")
    suspend fun platforms(
        @Path("type") type: String,
        @Query("watch_region") region: String = "PL",
        @Query("language") language: String = "pl-PL"
    ): com.example.myapplication.data.model.PlatformList

    @GET("discover/{type}")
    suspend fun discoverMovies(
        @Path("type") type: String,
        @QueryMap dates: Map<String, String>,
        @Query("watch_region") region: String = "PL",
        @Query("with_watch_providers") providers: String? = null,
        @Query("sort_by") order: String? = null,
        @Query("with_watch_monetization_types") offers: String = "flatrate|free|ads|rent|buy",
        @Query("include_adult") adult: Boolean = false,
        @Query("vote_count.gte") votes: Int? = null,
        @Query("with_genres") genreIds: String? = null,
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

    @GET("{type}/{movie_id}/recommendations")
    suspend fun getRecommendationsForMovie(
        @Path("movie_id") movieId: Int,
        @Path("type") type: String = "movie",
        @Query("language") language: String = "pl-PL",
        @Query("page") page: Int = 1
    ): MovieResponse
}
