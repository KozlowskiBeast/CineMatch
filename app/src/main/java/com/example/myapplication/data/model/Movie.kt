package com.example.myapplication.data.model

import com.google.gson.annotations.SerializedName

data class MovieResponse(
    val results: List<Movie>,
    @SerializedName("total_pages") val totalPages: Int = 1
) {
    fun hasNextPage(page: Int) = page < minOf(totalPages, 500)

    fun appendTo(previous: List<Movie>) = (previous + results).distinctBy { it.id }
}

data class Movie(
    val id: Int,
    val title: String,
    val overview: String,
    @SerializedName("poster_path")
    val posterPath: String?,
    @SerializedName("vote_average")
    val voteAverage: Double,
    @SerializedName("release_date")
    val releaseDate: String?
)
