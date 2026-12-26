package com.example.myapplication

import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapplication.data.local.MovieDatabase
import com.example.myapplication.data.local.entity.WatchedMovieEntity
import com.example.myapplication.data.repository.LibraryRepository
import com.example.myapplication.data.repository.clearUserPreferences
import com.example.myapplication.ui.components.PosterActions
import com.example.myapplication.ui.components.PosterViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class AccountAndPosterTest {
    @get:Rule val ui = createComposeRule()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test fun friendStatusShowsFourMinutes() {
        ui.setContent { com.example.myapplication.together.OnlineStatusHint() }
        ui.onNodeWithText("w ciągu ostatnich 4 minut", substring = true).assertIsDisplayed()
    }

    @Test fun clearOnlyConfirmedAccount() {
        val ctx = instrumentation.context
        fun prefs(name: String) = ctx.getSharedPreferences(name, 0)
        val keys = listOf("alice", "bob", "guest")
        for (key in keys) {
            prefs("settings").edit().putString("avatarUri_$key", key).apply()
            prefs("imports_v2").edit().putBoolean("${key}_true", true).apply()
            prefs("suggestions_$key").edit().putBoolean("seen", true).apply()
            prefs("match_history_$key").edit().putBoolean("history", true).apply()
        }
        clearUserPreferences(ctx, "alice")
        for (key in keys) {
            assertEquals(key != "alice", prefs("settings").contains("avatarUri_$key"))
            assertEquals(key != "alice", prefs("imports_v2").contains("${key}_true"))
            assertEquals(key != "alice", prefs("suggestions_$key").contains("seen"))
            assertEquals(key != "alice", prefs("match_history_$key").contains("history"))
        }
    }

    @Test fun posterMovesMovieFromQueueToWatched() {
        val db = Room.inMemoryDatabaseBuilder(instrumentation.targetContext, MovieDatabase::class.java).build()
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val library = LibraryRepository(db.movieDao())
            val vm = androidx.lifecycle.ViewModelProvider(store, object : androidx.lifecycle.ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                    PosterViewModel(library) as T
            })[PosterViewModel::class.java]
            val item = WatchedMovieEntity(5, "Kontakt", "", null, 8.0, "1997")
            val host = androidx.compose.material3.SnackbarHostState()
            ui.setContent {
                androidx.compose.runtime.CompositionLocalProvider(
                    com.example.myapplication.ui.components.LocalPosterHost provides host
                ) {
                    androidx.compose.foundation.layout.Column {
                        PosterActions(item, Modifier, vm)
                        androidx.compose.material3.SnackbarHost(host)
                    }
                }
            }
            ui.onNodeWithContentDescription("Dodaj do obejrzenia – Kontakt").performClick()
            ui.waitUntil(10000) { vm.saved.value.isNotEmpty() }
            ui.onNodeWithContentDescription("Usuń z listy do obejrzenia – Kontakt").assertExists()
            ui.onNodeWithContentDescription("Oznacz jako obejrzane – Kontakt").performClick()
            ui.waitUntil(10000) { vm.saved.value.isEmpty() && vm.watched.value.isNotEmpty() }
            ui.onNodeWithContentDescription("Obejrzane – Kontakt").assertIsNotEnabled()
            runBlocking {
                assertTrue(library.watchlist().first().isEmpty())
                assertEquals(5, library.getWatchedMovies().first().single().id)
            }
            ui.waitUntil(10000) { host.currentSnackbarData?.visuals?.message == "Oznaczono jako obejrzane" }
            ui.onNodeWithText("Cofnij").performClick()
            ui.waitUntil(10000) { vm.saved.value.isNotEmpty() && vm.watched.value.isEmpty() }
            runBlocking { assertEquals(5, library.watchlist().first().single().id) }
        } finally {
            ui.runOnIdle { store.clear() }
            db.close()
        }
    }
}
