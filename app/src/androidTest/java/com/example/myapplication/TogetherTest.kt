package com.example.myapplication

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class TogetherTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun tap(text: String) {
        ui.onNodeWithText(text).performScrollTo().performClick()
    }

    @Test fun twoPeopleCanFinishAnOfflineRound() {
        ui.waitUntil(30000) { ui.onAllNodesWithText("Match").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Match").performClick()
        tap("Utwórz pokój lokalny")
        ui.onNode(isToggleable()).performScrollTo().performClick()
        tap("Rozpocznij rundę")
        ui.onNodeWithText("Kod pokoju").assertDoesNotExist()
        repeat(5) { tap("Chcę obejrzeć") }
        tap("Zaczynam turę")
        tap("Chcę obejrzeć")
        repeat(4) { tap("Pomijam") }
        ui.onNodeWithText("Mamy dopasowanie!").assertExists()
        ui.onNodeWithText("Interstellar").assertExists()
        ui.onNodeWithText("Stranger Things").assertDoesNotExist()
        tap("Kolejna runda")
        ui.onNodeWithText("Interstellar").assertDoesNotExist()
        ui.onNodeWithText("Chcę obejrzeć").assertExists()
    }
}
