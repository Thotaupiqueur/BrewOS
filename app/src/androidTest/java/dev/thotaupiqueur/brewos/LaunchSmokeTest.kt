package dev.thotaupiqueur.brewos

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Starts the real application. It changes nothing beyond a first launch whose setup is skipped. */
@RunWith(AndroidJUnit4::class)
class LaunchSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun theApplicationStartsOnTheRecipesWithItsThreeSections() {
        val recipes = hasContentDescription("Nouvelle recette")
        val skipSetup = hasText("Passer la configuration")
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.onAllNodes(recipes or skipSetup).fetchSemanticsNodes().isNotEmpty()
        }
        // On a fresh installation, the first launch setup comes first.
        if (composeRule.onAllNodes(skipSetup).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNode(skipSetup).performScrollTo().performClick()
        }
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasContentDescription("Nouvelle recette")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Catalogue").assertIsDisplayed()
        composeRule.onNodeWithText("Réglages").assertIsDisplayed()
    }

    @Test
    fun applicationUsesTheFinalIdentifier() {
        assertEquals("dev.thotaupiqueur.brewos", composeRule.activity.packageName)
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}
