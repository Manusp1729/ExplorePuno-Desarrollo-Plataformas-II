package pe.edu.unap.explorepuno.feature.places

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import pe.edu.unap.explorepuno.core.designsystem.theme.RoamReadyTheme
import pe.edu.unap.explorepuno.domain.model.CacheStatus
import pe.edu.unap.explorepuno.domain.model.PlaceCategory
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

        composeRule.onNodeWithText("Monumento").assertIsDisplayed()
        composeRule.onNodeWithText("Belém Tower").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Guardar").performScrollTo().assertIsDisplayed()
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

        composeRule.onNodeWithText("Sin conexión: se muestran los datos descargados").assertIsDisplayed()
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
