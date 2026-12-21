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

        composeRule.onNodeWithText("Modo oscuro").assertIsDisplayed()
        composeRule.onNodeWithText("Sincronizar al abrir").assertIsDisplayed()
        composeRule.onNodeWithText("24 horas").assertIsDisplayed()
        composeRule.onNodeWithText("Restablecer datos de muestra").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun resetConfirmationExplainsWhatIsRetained() {
        composeRule.setContent { SettingsTestContent(SettingsUiState(showResetDialog = true)) }

        composeRule.onNodeWithText("¿Restablecer los datos de muestra?").assertIsDisplayed()
        composeRule.onNodeWithText("Se conservan el tema y las preferencias de caché.", substring = true)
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
