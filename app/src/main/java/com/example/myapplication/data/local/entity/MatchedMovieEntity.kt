package com.example.myapplication.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "matched_movies")
data class MatchedMovieEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val posterPath: String?,
    val voteAverage: Double,
    val matchType: String, // "LIKE", "REJECT", "SUPER_LIKE"
    val timestamp: Long = System.currentTimeMillis()
)