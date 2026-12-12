package com.example.myapplication.data.local.entity

import androidx.room.Entity
import com.example.myapplication.data.model.MediaType

@Entity(primaryKeys = ["type", "id"], tableName = "watched_movies")
data class WatchedMovieEntity(
    val id: Int,
    val title: String,
    val overview: String,
    val posterPath: String?,
    val voteAverage: Double,
    val releaseDate: String?,
    val userRating: Float? = null, // Moja własna ocena 1-10 (null = brak oceny)
    val timestamp: Long = System.currentTimeMillis(),
    val type: MediaType = MediaType.MOVIE
)
