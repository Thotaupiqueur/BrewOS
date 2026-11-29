package dev.thotaupiqueur.brewos

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.thotaupiqueur.brewos.ui.components.BottomBar
import dev.thotaupiqueur.brewos.ui.components.BottomTab
import dev.thotaupiqueur.brewos.ui.components.FilterRow
import dev.thotaupiqueur.brewos.ui.components.PrimaryButton
import dev.thotaupiqueur.brewos.ui.components.SecondaryButton
import dev.thotaupiqueur.brewos.ui.theme.BrewOsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DesignSystemTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun theChosenTabIsAnnouncedAsSelected() {
        composeRule.setContent {
            BrewOsTheme {
                var chosen by remember { mutableStateOf("a") }
                val tabs = listOf(
                    BottomTab("a", "Accueil", R.drawable.ic_home),
                    BottomTab("b", "Profil", R.drawable.ic_profile),
                )
                BottomBar(tabs, chosen, onSelect = { chosen = it })
            }
        }
        composeRule.onNode(hasText("Accueil") and isSelectable()).assertIsSelected()
        composeRule.onNode(hasText("Profil") and isSelectable()).assertIsNotSelected().performClick()
        composeRule.onNode(hasText("Profil") and isSelectable()).assertIsSelected()
    }

    @Test
    fun theChosenFilterIsAnnouncedAsSelected() {
        composeRule.setContent {
            BrewOsTheme {
                var chosen by remember { mutableStateOf("a") }
                FilterRow(listOf("a" to "Toutes", "b" to "Favoris"), chosen, onSelect = { chosen = it })
            }
        }
        composeRule.onNodeWithText("Toutes").assertIsSelected()
        composeRule.onNodeWithText("Favoris").assertIsNotSelected().performClick()
        composeRule.onNodeWithText("Favoris").assertIsSelected()
        composeRule.onNodeWithText("Toutes").assertIsNotSelected()
    }

    @Test
    fun theButtonsAnswerAndADisabledOneSaysSo() {
        var clicks = 0
        composeRule.setContent {
            BrewOsTheme {
                androidx.compose.foundation.layout.Column {
                    PrimaryButton("Préparer le brassin", { clicks++ })
                    SecondaryButton("Annuler", { clicks++ }, enabled = false)
                }
            }
        }
        composeRule.onNodeWithText("Préparer le brassin").performClick()
        composeRule.onNodeWithText("Annuler").assertIsNotEnabled()
        composeRule.runOnIdle { assertEquals(1, clicks) }
    }
}
