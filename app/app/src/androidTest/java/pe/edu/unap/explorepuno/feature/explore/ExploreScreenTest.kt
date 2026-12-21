package pe.edu.unap.explorepuno.feature.explore

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import pe.edu.unap.explorepuno.core.designsystem.theme.RoamReadyTheme
import pe.edu.unap.explorepuno.domain.model.CacheStatus
import org.junit.Rule
import org.junit.Test

class ExploreScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun cachedCityIsDisplayed() {
        composeRule.setContent {
            RoamReadyTheme(dynamicColor = false) {
                ExploreScreen(
                    uiState = state(),
                    onSearchQueryChanged = {},
                    onRefresh = {},
                    onDismissError = {},
                    onOpenCity = {},
                )
            }
        }

        composeRule.onNodeWithText("Lisbon").assertIsDisplayed()
        composeRule.onNodeWithText("✓ Disponible sin conexión · Actualizado: Justo ahora").assertIsDisplayed()
    }

    @Test
    fun offlineBannerIsDisplayedWithCachedContent() {
        composeRule.setContent {
            RoamReadyTheme(dynamicColor = false) {
                ExploreScreen(
                    uiState = state().copy(isOnline = false),
                    onSearchQueryChanged = {},
                    onRefresh = {},
                    onDismissError = {},
                    onOpenCity = {},
                )
            }
        }

        composeRule.onNodeWithText("Sin conexión: se muestran los datos descargados").assertIsDisplayed()
        composeRule.onNodeWithText("Lisbon").assertIsDisplayed()
    }

    @Test
    fun staleCacheWarningIsDisplayed() {
        composeRule.setContent {
            RoamReadyTheme(dynamicColor = false) {
                ExploreScreen(
                    uiState = state().copy(cacheStatus = CacheStatus.STALE),
                    onSearchQueryChanged = {},
                    onRefresh = {},
                    onDismissError = {},
                    onOpenCity = {},
                )
            }
        }

        composeRule.onNodeWithText("Los datos guardados pueden estar desactualizados").assertIsDisplayed()
    }

    private fun state() = ExploreUiState(
        isLoading = false,
        cities = listOf(
            CityUiModel(
                id = "lisbon",
                name = "Lisbon",
                country = "Portugal",
                description = "A cached city guide",
                imageUrl = "",
                lastUpdatedText = "Just now",
                cacheStatus = CacheStatus.FRESH,
            ),
        ),
        cacheStatus = CacheStatus.FRESH,
        lastSyncText = "Just now",
    )
}
