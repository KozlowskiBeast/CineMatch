package com.example.myapplication.data.local.entity

import androidx.room.Entity
import com.example.myapplication.data.model.MediaType

@Entity(primaryKeys = ["type", "id"], tableName = "matched_movies")
data class MatchedMovieEntity(
    val id: Int,
    val title: String,
    val posterPath: String?,
    val voteAverage: Double,
    val matchType: String, // "LIKE", "REJECT", "SUPER_LIKE"
    val timestamp: Long = System.currentTimeMillis(),
    val type: MediaType = MediaType.MOVIE
)