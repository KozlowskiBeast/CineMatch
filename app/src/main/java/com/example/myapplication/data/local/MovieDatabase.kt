package com.example.myapplication.data.local

import androidx.room.Database
import com.example.myapplication.data.local.entity.WatchlistEntity
import androidx.room.RoomDatabase
import com.example.myapplication.data.local.dao.MovieDao
import com.example.myapplication.data.local.entity.FavoriteGenreEntity
import com.example.myapplication.data.local.entity.MatchedMovieEntity
import com.example.myapplication.data.local.entity.WatchedMovieEntity

@Database(
    entities = [WatchedMovieEntity::class, FavoriteGenreEntity::class, MatchedMovieEntity::class, WatchlistEntity::class],
    version = 5,
    exportSchema = false
)
abstract class MovieDatabase : RoomDatabase() {
    abstract fun movieDao(): MovieDao
}
