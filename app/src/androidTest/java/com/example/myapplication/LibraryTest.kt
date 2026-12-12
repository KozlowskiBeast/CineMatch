package com.example.myapplication

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapplication.data.local.MovieDatabase
import com.example.myapplication.data.local.entity.MatchedMovieEntity
import com.example.myapplication.data.local.entity.WatchedMovieEntity
import com.example.myapplication.data.local.entity.WatchlistEntity
import com.example.myapplication.data.model.MediaType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibraryTest {
    @Test
    fun watchlistAndLikesAreIndependent() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, MovieDatabase::class.java).build()
        try {
            val dao = db.movieDao()
            val film = WatchlistEntity(MediaType.MOVIE, 7, "Film", null, "2024")
            val series = film.copy(type = MediaType.TV, title = "Serial")
            dao.saveForLater(film)
            dao.saveForLater(series)
            dao.saveForLater(series)
            assertEquals(2, dao.watchlist().first().size)
            dao.markWatched(WatchedMovieEntity(7, "Film", "", null, 8.0, null))
            assertEquals(listOf(series), dao.watchlist().first())
            assertTrue(dao.isWatched(7, MediaType.MOVIE).first())
            assertFalse(dao.isWatched(7, MediaType.TV).first())

            dao.insertMatchedMovie(MatchedMovieEntity(7, "Film", null, 8.0, "REJECT"))
            dao.insertMatchedMovie(MatchedMovieEntity(7, "Serial", null, 7.0, "SUPER_LIKE", type = MediaType.TV))
            assertEquals(MediaType.TV, dao.likedTitles().first().single().type)
            assertEquals(1, dao.libraryStats().first().films)
            assertEquals(1, dao.libraryStats().first().liked)
            dao.clearMatches()
            assertTrue(dao.likedTitles().first().isEmpty())
            assertTrue(dao.isSaved(MediaType.TV, 7).first())
            dao.removeSaved(MediaType.TV, 7)
            assertTrue(dao.watchlist().first().isEmpty())
        } finally {
            db.close()
        }
    }
}
