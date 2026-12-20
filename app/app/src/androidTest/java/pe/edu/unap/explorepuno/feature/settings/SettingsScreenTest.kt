package pe.edu.unap.explorepuno.feature.settings

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import pe.edu.unap.explorepuno.core.designsystem.theme.RoamReadyTheme
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun settingsControlsAreDisplayed() {
        composeRule.setContent { SettingsTestContent(SettingsUiState()) }

        composeRule.onNodeWithText("Dark mode").assertIsDisplayed()
        composeRule.onNodeWithText("Auto sync").assertIsDisplayed()
        composeRule.onNodeWithText("24 hours").assertIsDisplayed()
        composeRule.onNodeWithText("Reset demo data").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun resetConfirmationExplainsWhatIsRetained() {
        composeRule.setContent { SettingsTestContent(SettingsUiState(showResetDialog = true)) }

        composeRule.onNodeWithText("Reset RoamReady demo?").assertIsDisplayed()
        composeRule.onNodeWithText("Theme and cache preferences will stay.", substring = true)
            .assertIsDisplayed()
    }

    @androidx.compose.runtime.Composable
    private fun SettingsTestContent(state: SettingsUiState) {
        RoamReadyTheme(dynamicColor = false) {
            SettingsScreen(
                uiState = state,
                snackbarHostState = remember { SnackbarHostState() },
                onDarkModeChanged = {},
                onDynamicColorChanged = {},
                onAutoSyncChanged = {},
                onCacheExpirationChanged = {},
                onClearCache = {},
                onRequestReset = {},
                onConfirmReset = {},
                onCancelReset = {},
                onDismissError = {},
            )
        }
    }
}
