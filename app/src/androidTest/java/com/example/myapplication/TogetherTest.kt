package com.example.myapplication

import androidx.compose.ui.semantics.SemanticsProperties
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
        tap("Utwórz pokój")
        val code = ui.onNode(hasText("Pokój ", substring = true)).fetchSemanticsNode()
            .config[SemanticsProperties.Text].first().text.takeLast(6)
        ui.onNodeWithText("Pseudonim w pokoju").performTextReplacement("Gość testowy")
        ui.onNodeWithText("Kod pokoju").performTextInput(code)
        tap("Dołącz")
        repeat(5) { tap("Chcę obejrzeć") }
        tap("Zaczynam drugą turę")
        tap("Chcę obejrzeć")
        repeat(4) { tap("Pomijam") }
        ui.onNodeWithText("Mamy dopasowanie!").assertExists()
        ui.onNodeWithText("Interstellar").assertExists()
        ui.onNodeWithText("Stranger Things").assertDoesNotExist()
    }
}
