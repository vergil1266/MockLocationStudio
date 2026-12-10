package de.mocklocationstudio.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainScreenAndSetupChecklistAreVisible() {
        composeRule.onNodeWithTag("screen_title").assertIsDisplayed()
        composeRule.onNodeWithTag("main_screen").assertExists()
        composeRule.onNodeWithText("App als Mock-Location-App").assertExists()
        composeRule.onNodeWithText("Akku-Optimierung").assertExists()
    }

    @Test
    fun routeSelectorOffersPresets() {
        composeRule.onNodeWithTag("route_selector").performClick()
        composeRule.onNodeWithText("München – Altstadt").assertIsDisplayed()
        composeRule.onNodeWithText("Eigene Koordinate …").assertIsDisplayed()
    }
}
