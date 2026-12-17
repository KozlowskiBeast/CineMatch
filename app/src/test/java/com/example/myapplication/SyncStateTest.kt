package com.example.myapplication

import com.example.myapplication.data.repository.LibraryPart
import com.example.myapplication.data.repository.LibraryStatus
import com.example.myapplication.data.repository.LibrarySync
import org.junit.Assert.*
import org.junit.Test

class SyncStateTest {
    @Test fun requiresAllThreeServerSnapshots() {
        val state = LibrarySync()
        repeat(2) { state.received(LibraryPart.FILMS, false, false) }
        state.received(LibraryPart.PREFS, false, false)
        assertEquals(LibraryStatus.CONNECTING, state.status)
        state.received(LibraryPart.HISTORY, false, false)
        assertEquals(LibraryStatus.SYNCED, state.status)
    }

    @Test fun pendingWritesTakePriorityOverCache() {
        val state = LibrarySync()
        state.received(LibraryPart.FILMS, true, false)
        state.received(LibraryPart.PREFS, true, true)
        assertEquals(LibraryStatus.PENDING, state.status)
        state.received(LibraryPart.PREFS, false, false)
        assertEquals(LibraryStatus.CACHED, state.status)
        assertTrue(state.status.retry)
    }

    @Test fun emptyCacheDoesNotClearDataButConfirmedDeletionDoes() {
        val state = LibrarySync()
        assertFalse(state.replace(true, true, false))
        assertTrue(state.replace(false, true, false))
        assertTrue(state.replace(true, true, true))
        assertTrue(state.replace(true, false, false))
    }

    @Test fun staleSessionCannotChangeNewStatus() {
        val previous = LibrarySync()
        val current = LibrarySync()
        previous.fail(LibraryStatus.ACCESS)
        LibraryPart.entries.forEach { previous.received(it, false, false) }
        assertEquals(LibraryStatus.ACCESS, previous.status)
        assertEquals(LibraryStatus.CONNECTING, current.status)
    }
}
