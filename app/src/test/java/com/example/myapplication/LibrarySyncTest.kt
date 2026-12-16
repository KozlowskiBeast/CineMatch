package com.example.myapplication

import com.example.myapplication.data.local.entity.*
import com.example.myapplication.data.model.MediaType
import com.example.myapplication.data.repository.*
import org.junit.Assert.*
import org.junit.Test

class LibrarySyncTest {
    private val movie = WatchedMovieEntity(7,"Film","Opis",null,8.0,"2020",9f,100)
    private val like = MatchedMovieEntity(7,"Film",null,8.0,"LIKE",110)
    private val saved = WatchlistEntity(MediaType.TV,7,"Serial",null,"2023",123)
    @Test fun mergeKeepsSeriesSeparateAndCombinesFilmDecisions() {
        val docs = mergeLocal(listOf(movie),listOf(like),listOf(saved))
        assertEquals(setOf("movie_7","tv_7"), docs.keys)
        val film = LibraryItem(docs.getValue("movie_7"))
        assertEquals(movie,film.watched)
        assertEquals(like,film.decision)
        assertNull(film.saved)
        assertEquals(saved,LibraryItem(docs.getValue("tv_7")).saved)
    }
    @Test fun retriesKeepRemoteChangesAndExplicitRemovals() {
        val local = movie.fields() + like.fields()
        val remote = mapOf("reaction" to null,"reactedAt" to null,"rating" to 3.0,"watchedAt" to 20L)
        val result = remote + missingFields(remote,local)
        assertNull(LibraryItem(result).decision)
        assertEquals(3f,LibraryItem(result).watched?.userRating)
        assertTrue(missingFields(result,local).isEmpty())
    }
    @Test fun importDoesNotRestoreRemovedHistoryOrWatchlist() {
        val remote = mapOf("watchedAt" to null,"savedAt" to null)
        val input = movie.fields() + saved.copy(type=MediaType.MOVIE).fields()
        val item = LibraryItem(remote + missingFields(remote,input))
        assertNull(item.saved)
        assertNull(item.watched)
        assertFalse("rating" in item.data)
    }
    @Test fun firestoreNumberTypesRoundTrip() {
        val item = LibraryItem(movie.fields() + mapOf("id" to 7L, "rating" to 8.5))
        assertEquals(8.5f,item.watched?.userRating)
        assertEquals("movie_7",item.key)
    }
    @Test fun clearingReactionDoesNotClearOtherFields() {
        val item = LibraryItem(movie.fields() + like.fields() + mapOf("reaction" to null,"reactedAt" to null))
        assertEquals(movie,item.watched)
        assertNull(item.decision)
    }
}
