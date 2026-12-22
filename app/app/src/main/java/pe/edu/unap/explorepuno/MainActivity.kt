package pe.edu.unap.explorepuno

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import pe.edu.unap.explorepuno.core.designsystem.theme.ExplorePunoTheme
import pe.edu.unap.explorepuno.core.navegacion.AppNav
import pe.edu.unap.explorepuno.feature.autenticacion.AppSessionViewModel
import pe.edu.unap.explorepuno.feature.perfil.AppThemeViewModel

/** Punto de entrada: aplica el tema y entrega el control a la navegación (AppNav). */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ExplorePunoRaiz()
        }
    }
}

/** Lee el tema (modo oscuro) y la sesión guardada, y llama a AppNav. */
@Composable
private fun ExplorePunoRaiz(
    temaViewModel: AppThemeViewModel = hiltViewModel(),
    sesionViewModel: AppSessionViewModel = hiltViewModel(),
) {
    val ajustes by temaViewModel.settings.collectAsStateWithLifecycle()
    val sesion by sesionViewModel.session.collectAsStateWithLifecycle()
    ExplorePunoTheme(darkTheme = ajustes.darkModeEnabled, dynamicColor = ajustes.dynamicColorEnabled) {
        AppNav(sesion = sesion)
    }
}
