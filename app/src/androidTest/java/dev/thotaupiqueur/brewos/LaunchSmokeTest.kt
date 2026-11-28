package dev.thotaupiqueur.brewos

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LaunchSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchScreenShowsTheApplicationName() {
        composeRule.onNodeWithText("BrewOS").assertIsDisplayed()
    }

    @Test
    fun applicationUsesTheFinalIdentifier() {
        assertEquals("dev.thotaupiqueur.brewos", composeRule.activity.packageName)
    }
}
