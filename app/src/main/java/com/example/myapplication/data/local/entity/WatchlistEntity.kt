package com.example.myapplication.data.local.entity

import androidx.room.Entity
import com.example.myapplication.data.model.MediaType

@Entity(tableName = "watchlist", primaryKeys = ["type", "id"])
data class WatchlistEntity(
    val type: MediaType,
    val id: Int,
    val title: String,
    val posterPath: String?,
    val year: String?,
    val addedAt: Long = System.currentTimeMillis()
)
