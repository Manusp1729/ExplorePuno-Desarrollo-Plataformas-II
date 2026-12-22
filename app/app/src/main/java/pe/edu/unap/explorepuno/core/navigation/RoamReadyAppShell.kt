package pe.edu.unap.explorepuno.core.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import pe.edu.unap.explorepuno.core.designsystem.component.LoadingState
import pe.edu.unap.explorepuno.core.designsystem.component.RoamReadyBottomBar
import pe.edu.unap.explorepuno.core.designsystem.component.RoamReadyTopBar
import pe.edu.unap.explorepuno.domain.model.SessionState

@Composable
fun RoamReadyAppShell(session: SessionState) {
    if (session == SessionState.Loading) {
        LoadingState(modifier = Modifier.fillMaxSize(), message = "Abriendo ExplorePuno…")
        return
    }
    // Se decide una sola vez al abrir: con sesión guardada se entra directo a Explorar.
    val startDestination = rememberSaveable {
        if (session is SessionState.SignedIn) RoamReadyDestination.Explore.route else RoamReadyDestination.Login.route
    }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route ?: startDestination
    val currentTopLevel = topLevelDestinations
        .firstOrNull { it.destination.route == route }
        ?.destination
    val showBottomBar = route !in authRoutes
    val canNavigateBack = currentTopLevel == null && navController.previousBackStackEntry != null

    // Como primera pantalla, la portada de Login llega hasta arriba. Si se abrió desde otra, conserva «volver».
    val showTopBar = route != RoamReadyDestination.Login.route || canNavigateBack

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = if (showTopBar) ScaffoldDefaults.contentWindowInsets else WindowInsets.navigationBars,
        topBar = {
            if (showTopBar) {
                RoamReadyTopBar(
                    title = titleFor(route),
                    canNavigateBack = canNavigateBack,
                    onNavigateBack = navController::navigateUp,
                )
            }
        },
        bottomBar = {
            // Barra inferior en todas las pantallas salvo Login y Registro (RNF-01).
            if (showBottomBar) {
                RoamReadyBottomBar(
                    destinations = topLevelDestinations,
                    currentDestination = currentTopLevel,
                    onDestinationSelected = { destination ->
                        navController.navigate(destination.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        RoamReadyNavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        )
    }
}
