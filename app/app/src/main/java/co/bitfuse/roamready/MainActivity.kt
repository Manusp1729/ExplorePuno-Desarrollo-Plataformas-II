package co.bitfuse.roamready

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.bitfuse.roamready.core.designsystem.theme.RoamReadyTheme
import co.bitfuse.roamready.core.navigation.RoamReadyAppShell
import co.bitfuse.roamready.feature.settings.AppSettingsViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RoamReadyRoot()
        }
    }
}

@Composable
private fun RoamReadyRoot(viewModel: AppSettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    RoamReadyTheme(
        darkTheme = settings.darkModeEnabled,
        dynamicColor = settings.dynamicColorEnabled,
    ) {
        RoamReadyAppShell()
    }
}
