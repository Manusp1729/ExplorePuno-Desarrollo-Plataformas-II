package pe.edu.unap.explorepuno.feature.itinerary

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import pe.edu.unap.explorepuno.core.designsystem.theme.RoamReadyTheme
import org.junit.Rule
import org.junit.Test

class ItineraryScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun emptyItineraryShowsCreateWorkflow() {
        composeRule.setContent {
            RoamReadyTheme(dynamicColor = false) {
                ItineraryScreen(
                    uiState = ItineraryUiState(
                        isLoading = false,
                        cityOptions = listOf(ItineraryCityOptionUiModel("lisbon", "Lisbon")),
                    ),
                    onTitleChanged = {},
                    onCitySelected = {},
                    onCreate = {},
                    onAddPlace = { _, _ -> },
                    onRemovePlace = { _, _ -> },
                    onVisitedChanged = { _, _, _ -> },
                    onDismissError = {},
                )
            }
        }

        composeRule.onNodeWithText("Planea un viaje nuevo").assertIsDisplayed()
        composeRule.onNodeWithText("Lisbon").assertIsDisplayed()
        composeRule.onNodeWithText("Todavía no planeaste viajes").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun itineraryShowsPlacesProgressAndAddOptions() {
        composeRule.setContent {
            RoamReadyTheme(dynamicColor = false) {
                ItineraryScreen(
                    uiState = ItineraryUiState(
                        isLoading = false,
                        itineraries = listOf(
                            ItineraryUiModel(
                                id = "trip-1",
                                title = "Cape Town weekend",
                                cityName = "Cape Town",
                                places = listOf(
                                    ItineraryPlaceUiModel("table-mountain", "Table Mountain", "Nature", true),
                                ),
                                availablePlaces = listOf(
                                    ItineraryPlaceOptionUiModel("museum", "Zeitz MOCAA"),
                                ),
                                visitedCount = 1,
                            ),
                        ),
                    ),
                    onTitleChanged = {},
                    onCitySelected = {},
                    onCreate = {},
                    onAddPlace = { _, _ -> },
                    onRemovePlace = { _, _ -> },
                    onVisitedChanged = { _, _, _ -> },
                    onDismissError = {},
                )
            }
        }

        composeRule.onNodeWithText("Cape Town weekend").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Cape Town · 1/1 visitados").assertIsDisplayed()
        composeRule.onNodeWithText("Table Mountain").assertIsDisplayed()
        composeRule.onNodeWithText("Zeitz MOCAA").assertIsDisplayed()
    }
}
