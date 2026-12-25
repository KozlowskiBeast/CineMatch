package com.example.myapplication.together

import com.example.myapplication.data.api.Browse

data class MatchFilters(
    val genres: Set<Int> = emptySet(),
    val platforms: Set<Int> = emptySet(),
    val anyGenre: Boolean = false
) {
    fun request(choice: Choice, score: Int) = Browse(
        type = choice.type, ratings = score.toFloat()..10f, genres = if (anyGenre) emptySet() else genres,
        anyGenres = if (anyGenre) genres else emptySet(), platforms = platforms
    )
}

data class RoundOptions(val choice: Choice, val score: Int, val filters: MatchFilters)

data class MatchRecord(
    val key: String,
    val time: Long,
    val players: Int,
    val majority: Boolean,
    val matches: List<Pick>,
    val participants: List<String>? = null
)
