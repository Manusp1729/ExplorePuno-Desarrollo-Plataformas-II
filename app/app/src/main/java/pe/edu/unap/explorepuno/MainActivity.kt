package pe.edu.unap.explorepuno

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.core.designsystem.theme.RoamReadyTheme
import pe.edu.unap.explorepuno.core.navigation.RoamReadyAppShell
import pe.edu.unap.explorepuno.feature.auth.AppSessionViewModel
import pe.edu.unap.explorepuno.feature.settings.AppSettingsViewModel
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
private fun RoamReadyRoot(
    viewModel: AppSettingsViewModel = hiltViewModel(),
    sessionViewModel: AppSessionViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val session by sessionViewModel.session.collectAsStateWithLifecycle()
    RoamReadyTheme(
        darkTheme = settings.darkModeEnabled,
        dynamicColor = settings.dynamicColorEnabled,
    ) {
        RoamReadyAppShell(session = session)
    }
}
