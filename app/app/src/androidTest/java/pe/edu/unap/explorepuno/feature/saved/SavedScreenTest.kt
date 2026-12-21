package pe.edu.unap.explorepuno.feature.saved

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import pe.edu.unap.explorepuno.core.designsystem.theme.RoamReadyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SavedScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun emptyStateIsDisplayed() {
        composeRule.setContent {
            RoamReadyTheme(dynamicColor = false) {
                SavedScreen(
                    uiState = SavedUiState(isLoading = false),
                    onRemove = {},
                    onDismissError = {},
                    onOpenCity = {},
                )
            }
        }

        composeRule.onNodeWithText("Todavía no guardaste lugares").assertIsDisplayed()
    }

    @Test
    fun savedPlaceWorksOfflineAndCanBeRemoved() {
        var removedId: String? = null
        composeRule.setContent {
            RoamReadyTheme(dynamicColor = false) {
                SavedScreen(
                    uiState = state(),
                    onRemove = { removedId = it },
                    onDismissError = {},
                    onOpenCity = {},
                )
            }
        }

        composeRule.onNodeWithText("Sin conexión: se muestran los datos descargados").assertIsDisplayed()
        composeRule.onNodeWithText("Belém Tower").assertIsDisplayed()
        composeRule.onNodeWithText("Quitar").performClick()
        assertEquals("belem-tower", removedId)
    }

    private fun state() = SavedUiState(
        isLoading = false,
        isOnline = false,
        groups = listOf(
            SavedCityGroupUiModel(
                cityId = "lisbon",
                cityName = "Lisbon",
                places = listOf(
                    SavedPlaceUiModel(
                        id = "belem-tower",
                        name = "Belém Tower",
                        description = "Riverside landmark",
                        categoryText = "Landmark",
                        imageUrl = "",
                        ratingText = "4.6",
                    ),
                ),
            ),
        ),
    )
}
