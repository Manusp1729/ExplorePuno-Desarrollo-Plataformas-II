package pe.edu.unap.explorepuno.feature.citydetail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import pe.edu.unap.explorepuno.core.designsystem.theme.RoamReadyTheme
import pe.edu.unap.explorepuno.domain.model.CacheStatus
import org.junit.Rule
import org.junit.Test

class CityDetailScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun cachedGuideShowsOverviewTipsAndPopularPlaces() {
        composeRule.setContent {
            RoamReadyTheme(dynamicColor = false) {
                CityDetailScreen(
                    uiState = CityDetailUiState(
                        isLoading = false,
                        city = CityDetailUiModel(
                            id = "lisbon",
                            name = "Lisbon",
                            country = "Portugal",
                            description = "A cached city guide",
                            imageUrl = "",
                            travelTips = listOf("Start early"),
                            lastUpdatedText = "Just now",
                            cacheStatus = CacheStatus.FRESH,
                        ),
                        popularPlaces = listOf(PlacePreviewUiModel("tower", "Belém Tower", "Landmark", "4.6")),
                    ),
                    onRefresh = {},
                    onDismissError = {},
                    onOpenPlaces = {},
                )
            }
        }

        composeRule.onNodeWithText("Lisbon").assertIsDisplayed()
        composeRule.onNodeWithText("Consejos de viaje").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Belém Tower").performScrollTo().assertIsDisplayed()
    }
}
