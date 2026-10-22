package com.example.myapplication.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_genres")
data class FavoriteGenreEntity(
    @PrimaryKey val id: Int,
    val name: String
)
