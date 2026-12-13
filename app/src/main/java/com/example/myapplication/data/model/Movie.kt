package com.example.myapplication.data.model

import com.google.gson.annotations.SerializedName

enum class MediaType(val path: String, val label: String) {
    MOVIE("movie", "Film"),
    TV("tv", "Serial")
}

data class MovieResponse(
    val results: List<Movie>,
    @SerializedName("total_pages") val totalPages: Int = 1
) {
    fun hasNextPage(page: Int) = page < minOf(totalPages, 500)

    fun appendTo(previous: List<Movie>) = (previous + results).distinctBy { it.key }

    fun interleave(other: MovieResponse): MovieResponse {
        val titles = buildList {
            repeat(maxOf(results.size, other.results.size)) { index ->
                results.getOrNull(index)?.let { add(it) }
                other.results.getOrNull(index)?.let { add(it) }
            }
        }
        return MovieResponse(titles, maxOf(totalPages, other.totalPages))
    }
}

data class Movie(
    val id: Int,
    @SerializedName("title") private val filmTitle: String?,
    val overview: String,
    @SerializedName("poster_path")
    val posterPath: String?,
    @SerializedName("vote_average")
    val voteAverage: Double,
    @SerializedName(value = "release_date", alternate = ["first_air_date"])
    val releaseDate: String?,
    @SerializedName("name") private val seriesName: String? = null,
    val adult: Boolean = false,
    @SerializedName("genre_ids") val genreIds: List<Int>? = null,
    val inCinema: Boolean = false
) {
    val type get() = if (seriesName != null) MediaType.TV else MediaType.MOVIE
    val title get() = seriesName ?: filmTitle.orEmpty()
    val key get() = "${type.path}/$id"
    val badge get() = listOfNotNull(if (inCinema) "W kinach" else type.label, releaseDate?.take(4)?.ifBlank { null }).joinToString(" · ")
}
