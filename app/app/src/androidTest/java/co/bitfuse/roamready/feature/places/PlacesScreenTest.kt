package co.bitfuse.roamready.feature.places

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import co.bitfuse.roamready.core.designsystem.theme.RoamReadyTheme
import co.bitfuse.roamready.domain.model.CacheStatus
import co.bitfuse.roamready.domain.model.PlaceCategory
import org.junit.Rule
import org.junit.Test

class PlacesScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun cachedPlacesAndCategoryFiltersAreDisplayed() {
        composeRule.setContent {
            RoamReadyTheme(dynamicColor = false) {
                PlacesScreen(
                    uiState = state(),
                    onSearchQueryChanged = {},
                    onCategorySelected = {},
                    onRefresh = {},
                    onSaveToggled = {},
                    onDismissError = {},
                )
            }
        }

        composeRule.onNodeWithText("Landmark").assertIsDisplayed()
        composeRule.onNodeWithText("Belém Tower").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Save").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun offlineBannerKeepsCachedPlaceVisible() {
        composeRule.setContent {
            RoamReadyTheme(dynamicColor = false) {
                PlacesScreen(
                    uiState = state().copy(isOnline = false),
                    onSearchQueryChanged = {},
                    onCategorySelected = {},
                    onRefresh = {},
                    onSaveToggled = {},
                    onDismissError = {},
                )
            }
        }

        composeRule.onNodeWithText("You're offline — showing downloaded guides").assertIsDisplayed()
        composeRule.onNodeWithText("Belém Tower").performScrollTo().assertIsDisplayed()
    }

    private fun state() = PlacesUiState(
        isLoading = false,
        cityName = "Lisbon",
        places = listOf(
            PlaceUiModel(
                id = "belem-tower",
                cityId = "lisbon",
                name = "Belém Tower",
                description = "Riverside landmark",
                category = PlaceCategory.LANDMARK,
                categoryText = "Landmark",
                imageUrl = "",
                ratingText = "4.6",
                isSaved = false,
            ),
        ),
        cacheStatus = CacheStatus.FRESH,
    )
}
