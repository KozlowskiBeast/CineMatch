package com.example.myapplication

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.myapplication.ui.screens.SearchFeedback
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SearchFeedbackTest {
    @get:Rule val ui = createComposeRule()

    @Test fun retryAndRemoveFiltersAreDifferentActions() {
        val error = mutableStateOf<String?>("Brak sieci")
        var action = ""
        ui.setContent {
            SearchFeedback(
                error = error.value, hasMore = false, busy = false,
                hasFilters = true, hasQuery = true, hasPlatforms = false,
                retry = { action = "retry"; error.value = null },
                loadMore = {}, reset = { action = "reset" },
                clearQuery = {}, selectPlatforms = {}, refresh = {}
            )
        }
        ui.onNodeWithText("Brak sieci").assertIsDisplayed()
        ui.onNodeWithText("Spróbuj ponownie").performClick()
        ui.runOnIdle { assertEquals("retry", action) }
        ui.onNodeWithText("Wyczyść filtry").performClick()
        ui.runOnIdle { assertEquals("reset", action) }
    }
}
