package com.example.myapplication

import androidx.room.Room
import com.example.myapplication.data.repository.LibraryRepository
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
            val library = LibraryRepository(db.movieDao())
            val film = WatchlistEntity(MediaType.MOVIE, 7, "Film", null, "2024")
            val series = film.copy(type = MediaType.TV, title = "Serial")
            library.saveForLater(film)
            library.saveForLater(series)
            library.saveForLater(series)
            assertEquals(2, library.watchlist().first().size)
            library.markWatched(WatchedMovieEntity(7, "Film", "", null, 8.0, null))
            assertEquals(listOf(series), library.watchlist().first())
            assertTrue(library.isWatched(7, MediaType.MOVIE).first())
            assertFalse(library.isWatched(7, MediaType.TV).first())

            library.insertMatchedMovie(MatchedMovieEntity(7, "Film", null, 8.0, "REJECT"))
            library.insertMatchedMovie(MatchedMovieEntity(7, "Serial", null, 7.0, "SUPER_LIKE", type = MediaType.TV))
            assertEquals(MediaType.TV, library.likedTitles().first().single().type)
            assertEquals(1, library.libraryStats().first().films)
            assertEquals(1, library.libraryStats().first().liked)
            library.clearMatches()
            assertTrue(library.likedTitles().first().isEmpty())
            assertTrue(library.isSaved(MediaType.TV, 7).first())
            library.removeSaved(MediaType.TV, 7)
            assertTrue(library.watchlist().first().isEmpty())
        } finally {
            db.close()
        }
    }
}
