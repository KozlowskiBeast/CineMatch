package com.example.myapplication.data.repository

import com.example.myapplication.data.local.dao.MovieDao
import com.example.myapplication.data.local.entity.FavoriteGenreEntity
import com.example.myapplication.data.local.entity.MatchedMovieEntity
import com.example.myapplication.data.local.entity.WatchedMovieEntity
import com.example.myapplication.data.local.entity.WatchlistEntity
import com.example.myapplication.data.model.MediaType
import javax.inject.Inject
import javax.inject.Singleton

/** The library boundary. Keep compound operations atomic in the backing store. */
@Singleton
class LibraryRepository @Inject constructor(private val local: MovieDao) {
    fun libraryStats() = local.libraryStats()
    fun watchlist() = local.watchlist()
    fun isSaved(type: MediaType, id: Int) = local.isSaved(type, id)
    suspend fun saveForLater(item: WatchlistEntity) = local.saveForLater(item)
    suspend fun removeSaved(type: MediaType, id: Int) = local.removeSaved(type, id)

    fun getWatchedMovies() = local.getWatchedMovies()
    fun isWatched(id: Int, type: MediaType) = local.isWatched(id, type)
    suspend fun markWatched(movie: WatchedMovieEntity) = local.markWatched(movie)
    suspend fun updateWatchedMovieRating(movieId: Int, type: MediaType, userRating: Float) =
        local.updateWatchedMovieRating(movieId, type, userRating)
    suspend fun deleteWatchedMovie(movie: WatchedMovieEntity) = local.deleteWatchedMovie(movie)

    fun getMatchedMovies() = local.getMatchedMovies()
    fun likedTitles() = local.likedTitles()
    suspend fun insertMatchedMovie(movie: MatchedMovieEntity) = local.insertMatchedMovie(movie)
    suspend fun clearMatches() = local.clearMatches()

    fun getFavoriteGenres() = local.getFavoriteGenres()
    suspend fun replaceFavoriteGenres(genres: List<FavoriteGenreEntity>) =
        local.replaceFavoriteGenres(genres)
}
