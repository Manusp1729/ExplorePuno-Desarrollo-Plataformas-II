package co.bitfuse.roamready.core.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import co.bitfuse.roamready.core.designsystem.component.RoamReadyBottomBar
import co.bitfuse.roamready.core.designsystem.component.RoamReadyTopBar

@Composable
fun RoamReadyAppShell() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route ?: RoamReadyDestination.Explore.route
    val currentTopLevel = topLevelDestinations
        .firstOrNull { it.destination.route == route }
        ?.destination
    val title = when (route) {
        RoamReadyDestination.CityDetail.route -> RoamReadyDestination.CityDetail.title
        RoamReadyDestination.Places.route -> RoamReadyDestination.Places.title
        else -> currentTopLevel?.title ?: RoamReadyDestination.Explore.title
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            RoamReadyTopBar(
                title = title,
                canNavigateBack = currentTopLevel == null,
                onNavigateBack = navController::navigateUp,
            )
        },
        bottomBar = {
            if (currentTopLevel != null) {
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
            modifier = Modifier.padding(innerPadding),
        )
    }
}
