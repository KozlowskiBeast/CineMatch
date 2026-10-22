package com.example.myapplication.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "watched_movies")
data class WatchedMovieEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val overview: String,
    val posterPath: String?,
    val voteAverage: Double,
    val releaseDate: String?,
    val userRating: Float? = null, // Moja własna ocena 1-10 (null = brak oceny)
    val timestamp: Long = System.currentTimeMillis()
)
