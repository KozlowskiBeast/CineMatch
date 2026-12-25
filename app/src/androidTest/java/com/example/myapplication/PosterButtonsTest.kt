package com.example.myapplication

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.myapplication.ui.components.PosterButtons
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PosterButtonsTest {
    @get:Rule val ui = createComposeRule()

    @Test fun actionsDoNotOpenDetails() {
        val saved = mutableStateOf(false)
        val seen = mutableStateOf(false)
        var opened = 0
        ui.setContent {
            Box(Modifier.clickable { opened++ }) {
                PosterButtons("Solaris", saved.value, seen.value,
                    { seen.value = true; saved.value = false }, { saved.value = !saved.value })
            }
        }
        val add = ui.onNodeWithContentDescription("Dodaj do obejrzenia – Solaris")
        add.performClick()
        ui.onNodeWithContentDescription("Usuń z listy do obejrzenia – Solaris").performClick()
        add.performClick()
        ui.onNodeWithContentDescription("Oznacz jako obejrzane – Solaris").performClick()
        ui.onNodeWithContentDescription("Obejrzane – Solaris").assertIsNotEnabled()
        add.assertExists()
        ui.runOnIdle { assertEquals(0, opened) }
    }
}
