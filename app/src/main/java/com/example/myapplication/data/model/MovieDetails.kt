package com.example.myapplication.data.model

import com.google.gson.annotations.SerializedName

data class MovieDetails(
    val id: Int,
    @SerializedName(value = "title", alternate = ["name"])
    val title: String,
    val overview: String?,
    @SerializedName("poster_path")
    val posterPath: String?,
    @SerializedName("backdrop_path")
    val backdropPath: String?,
    @SerializedName("vote_average")
    val voteAverage: Double,
    @SerializedName(value = "release_date", alternate = ["first_air_date"])
    val releaseDate: String?,
    val runtime: Int?,
    val genres: List<Genre>?,
    @SerializedName("number_of_seasons") val seasons: Int? = null,
    @SerializedName("number_of_episodes") val episodes: Int? = null,
    @SerializedName("episode_run_time") val episodeMinutes: List<Int>? = null,
    val status: String? = null
)
