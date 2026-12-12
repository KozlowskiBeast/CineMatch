package com.example.myapplication.di

import android.content.Context
import androidx.room.Room
import com.example.myapplication.data.local.MovieDatabase
import com.example.myapplication.data.local.dao.MovieDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MovieDatabase {
        return Room.databaseBuilder(
            context,
            MovieDatabase::class.java,
            "movie_recommender_db"
        )
        .addMigrations(object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS matched_movies (
                        id INTEGER NOT NULL PRIMARY KEY, title TEXT NOT NULL, posterPath TEXT,
                        voteAverage REAL NOT NULL, matchType TEXT NOT NULL, timestamp INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        })
        .addMigrations(object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE watched_movies ADD COLUMN userRating REAL")
            }
        })
        .addMigrations(object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE watched_v4 (
                        id INTEGER NOT NULL, title TEXT NOT NULL, overview TEXT NOT NULL,
                        posterPath TEXT, voteAverage REAL NOT NULL, releaseDate TEXT,
                        userRating REAL, timestamp INTEGER NOT NULL, type TEXT NOT NULL,
                        PRIMARY KEY(type, id)
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO watched_v4 SELECT id, title, overview, posterPath, voteAverage,
                        releaseDate, userRating, timestamp, 'MOVIE' FROM watched_movies
                """.trimIndent())
                db.execSQL("DROP TABLE watched_movies")
                db.execSQL("ALTER TABLE watched_v4 RENAME TO watched_movies")
                db.execSQL("""
                    CREATE TABLE matched_v4 (
                        id INTEGER NOT NULL, title TEXT NOT NULL, posterPath TEXT,
                        voteAverage REAL NOT NULL, matchType TEXT NOT NULL, timestamp INTEGER NOT NULL,
                        type TEXT NOT NULL, PRIMARY KEY(type, id)
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO matched_v4 SELECT id, title, posterPath, voteAverage,
                        matchType, timestamp, 'MOVIE' FROM matched_movies
                """.trimIndent())
                db.execSQL("DROP TABLE matched_movies")
                db.execSQL("ALTER TABLE matched_v4 RENAME TO matched_movies")
            }
        })
        .addMigrations(object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE watchlist (
                        type TEXT NOT NULL, id INTEGER NOT NULL, title TEXT NOT NULL,
                        posterPath TEXT, year TEXT, addedAt INTEGER NOT NULL,
                        PRIMARY KEY(type, id)
                    )
                """.trimIndent())
            }
        })
        .build()
    }

    @Provides
    fun provideMovieDao(database: MovieDatabase): MovieDao {
        return database.movieDao()
    }
}
