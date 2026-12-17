package com.example.myapplication

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class SearchFiltersTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun applyingFiltersKeepsTitle() {
        ui.waitUntil(30000) { ui.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        ui.onNode(hasSetTextAction()).performTextReplacement("Interstellar")
        ui.onNodeWithContentDescription("Filtry").performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithText("Zastosuj filtry").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Zastosuj filtry").assertIsDisplayed().performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithText("Zastosuj filtry").fetchSemanticsNodes().isEmpty() }
        ui.onNode(hasSetTextAction() and hasText("Interstellar")).assertExists()
    }
}
