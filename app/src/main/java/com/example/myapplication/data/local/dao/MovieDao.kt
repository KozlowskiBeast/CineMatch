package com.example.myapplication.data.local.dao

import com.example.myapplication.data.model.MediaType
import androidx.room.Dao
import androidx.room.Transaction
import com.example.myapplication.data.local.entity.WatchlistEntity
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.myapplication.data.local.entity.FavoriteGenreEntity
import com.example.myapplication.data.local.entity.MatchedMovieEntity
import com.example.myapplication.data.local.entity.WatchedMovieEntity
import kotlinx.coroutines.flow.Flow

data class LibraryStats(val films: Int = 0, val series: Int = 0, val liked: Int = 0)

@Dao
interface MovieDao {
    @Query("""
        SELECT (SELECT COUNT(*) FROM watched_movies WHERE type = 'MOVIE') AS films,
               (SELECT COUNT(*) FROM watched_movies WHERE type = 'TV') AS series,
               (SELECT COUNT(*) FROM matched_movies WHERE matchType IN ('LIKE', 'SUPER_LIKE')) AS liked
    """)
    fun libraryStats(): Flow<LibraryStats>

    @Query("SELECT * FROM watchlist ORDER BY addedAt DESC")
    fun watchlist(): Flow<List<WatchlistEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM watchlist WHERE type = :type AND id = :id)")
    fun isSaved(type: MediaType, id: Int): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun saveForLater(item: WatchlistEntity)

    @Query("DELETE FROM watchlist WHERE type = :type AND id = :id")
    suspend fun removeSaved(type: MediaType, id: Int)

    @Query("""DELETE FROM watched_movies WHERE type = :type AND id = :id
        AND timestamp = :time AND userRating IS NULL
        AND NOT EXISTS (SELECT 1 FROM watchlist WHERE type = :type AND id = :id)""")
    suspend fun removeUnrated(type: MediaType, id: Int, time: Long): Int

    @Transaction
    suspend fun undoWatched(movie: WatchedMovieEntity, previous: WatchlistEntity?): Boolean {
        if (removeUnrated(movie.type, movie.id, movie.timestamp) != 1) return false
        if (previous != null) saveForLater(previous)
        return true
    }

    @Transaction
    suspend fun markWatched(movie: WatchedMovieEntity) {
        insertWatchedMovie(movie)
        removeSaved(movie.type, movie.id)
    }

    @Query("SELECT * FROM matched_movies WHERE matchType IN ('LIKE', 'SUPER_LIKE') ORDER BY timestamp DESC")
    fun likedTitles(): Flow<List<MatchedMovieEntity>>

    @Query("DELETE FROM matched_movies")
    suspend fun clearMatches()

    @Query("SELECT EXISTS(SELECT 1 FROM watched_movies WHERE type = :type AND id = :id)")
    fun isWatched(id: Int, type: MediaType): Flow<Boolean>


    // --- Watched Movies ---
    @Query("SELECT * FROM watched_movies ORDER BY timestamp DESC")
    fun getWatchedMovies(): Flow<List<WatchedMovieEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWatchedMovie(movie: WatchedMovieEntity)

    @Query("UPDATE watched_movies SET userRating = :userRating WHERE type = :type AND id = :movieId")
    suspend fun updateWatchedMovieRating(movieId: Int, type: MediaType, userRating: Float)

    @Delete
    suspend fun deleteWatchedMovie(movie: WatchedMovieEntity)

    // --- Matched Movies ---
    @Query("SELECT * FROM matched_movies ORDER BY timestamp DESC")
    fun getMatchedMovies(): Flow<List<MatchedMovieEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatchedMovie(movie: MatchedMovieEntity)

    // --- Favorite Genres ---
    @Query("SELECT * FROM favorite_genres")
    fun getFavoriteGenres(): Flow<List<FavoriteGenreEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoriteGenre(genre: FavoriteGenreEntity)

    @Query("DELETE FROM favorite_genres")
    suspend fun clearFavoriteGenres()

    @Transaction
    suspend fun replaceFavoriteGenres(genres: List<FavoriteGenreEntity>) {
        clearFavoriteGenres()
        genres.forEach { insertFavoriteGenre(it) }
    }

    @Delete
    suspend fun deleteFavoriteGenre(genre: FavoriteGenreEntity)
}
