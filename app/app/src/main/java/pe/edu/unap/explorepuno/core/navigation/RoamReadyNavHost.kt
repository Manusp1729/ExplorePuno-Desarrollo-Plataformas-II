package pe.edu.unap.explorepuno.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import pe.edu.unap.explorepuno.domain.model.User
import pe.edu.unap.explorepuno.feature.auth.LoginRoute
import pe.edu.unap.explorepuno.feature.auth.RegisterRoute
import pe.edu.unap.explorepuno.feature.business.MyBusinessesRoute
import pe.edu.unap.explorepuno.feature.catalog.CatalogRoute
import pe.edu.unap.explorepuno.feature.citydetail.CityDetailRoute
import pe.edu.unap.explorepuno.feature.favorites.FavoritesRoute
import pe.edu.unap.explorepuno.feature.map.MapRoute
import pe.edu.unap.explorepuno.feature.placedetail.PlaceDetailRoute
import pe.edu.unap.explorepuno.feature.places.PlacesRoute
import pe.edu.unap.explorepuno.feature.profile.ProfileRoute
import pe.edu.unap.explorepuno.feature.settings.SettingsRoute
import pe.edu.unap.explorepuno.feature.synccenter.SyncCenterRoute
import pe.edu.unap.explorepuno.feature.trips.TripDetailRoute
import pe.edu.unap.explorepuno.feature.trips.TripsRoute

@Composable
fun RoamReadyNavHost(
    navController: NavHostController,
    startDestination: String,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        composable(RoamReadyDestination.Login.route) {
            LoginRoute(
                onSignedIn = navController::finishAuthFlow,
                onContinueAsGuest = { navController.resetTo(RoamReadyDestination.Explore.route) },
                onOpenRegister = { navController.navigate(RoamReadyDestination.Register.route) },
            )
        }
        composable(RoamReadyDestination.Register.route) {
            RegisterRoute(
                onRegistered = navController::finishAuthFlow,
                onOpenLogin = {
                    if (!navController.popBackStack(RoamReadyDestination.Login.route, inclusive = false)) {
                        navController.navigate(RoamReadyDestination.Login.route)
                    }
                },
            )
        }
        // Explorar es el catálogo real de I2 (GET /lugares). Las pantallas de ciudades de RoamReady
        // quedan solo detrás de Favoritos hasta que I4 los conecte al backend.
        composable(RoamReadyDestination.Explore.route) {
            CatalogRoute(
                onOpenPlace = { placeId ->
                    navController.navigate(RoamReadyDestination.PlaceDetail.route(placeId))
                },
            )
        }
        composable(RoamReadyDestination.PlaceDetail.route) {
            PlaceDetailRoute(onOpenLogin = { navController.navigate(RoamReadyDestination.Login.route) })
        }
        composable(RoamReadyDestination.CityDetail.route) { backStackEntry ->
            val cityId = backStackEntry.arguments?.getString("cityId").orEmpty()
            CityDetailRoute(
                onOpenPlaces = {
                    navController.navigate(RoamReadyDestination.Places.route(cityId))
                },
            )
        }
        composable(RoamReadyDestination.Places.route) {
            PlacesRoute()
        }
        composable(RoamReadyDestination.Map.route) {
            MapRoute(
                onOpenPlace = { placeId -> navController.navigate(RoamReadyDestination.PlaceDetail.route(placeId)) },
                onOpenLogin = { navController.navigate(RoamReadyDestination.Login.route) },
            )
        }
        // Favoritos y recomendaciones de I4 desde el servidor (CA-05).
        composable(RoamReadyDestination.Saved.route) {
            FavoritesRoute(
                onOpenPlace = { placeId -> navController.navigate(RoamReadyDestination.PlaceDetail.route(placeId)) },
                onOpenLogin = { navController.navigate(RoamReadyDestination.Login.route) },
            )
        }
        // Itinerarios de I3 guardados en el servidor.
        composable(RoamReadyDestination.Itinerary.route) {
            TripsRoute(
                onOpenTrip = { tripId -> navController.navigate(RoamReadyDestination.TripDetail.route(tripId)) },
                onOpenLogin = { navController.navigate(RoamReadyDestination.Login.route) },
            )
        }
        composable(RoamReadyDestination.TripDetail.route) {
            TripDetailRoute(
                onDeleted = { navController.popBackStack() },
                onOpenPlace = { placeId -> navController.navigate(RoamReadyDestination.PlaceDetail.route(placeId)) },
                onExplore = navController::openMapTab,
            )
        }
        composable(RoamReadyDestination.Profile.route) {
            ProfileRoute(
                onOpenLogin = { navController.navigate(RoamReadyDestination.Login.route) },
                onOpenRegister = { navController.navigate(RoamReadyDestination.Register.route) },
                onOpenMyBusinesses = { navController.navigate(RoamReadyDestination.MyBusinesses.route) },
                onOpenSettings = { navController.navigate(RoamReadyDestination.Settings.route) },
                onOpenSyncCenter = { navController.navigate(RoamReadyDestination.SyncCenter.route) },
                onLoggedOut = { navController.resetTo(RoamReadyDestination.Login.route) },
            )
        }
        composable(RoamReadyDestination.MyBusinesses.route) { MyBusinessesRoute() }
        composable(RoamReadyDestination.SyncCenter.route) { SyncCenterRoute() }
        composable(RoamReadyDestination.Settings.route) { SettingsRoute() }
    }
}

/** Cambia a la pestaña Mapa igual que la barra inferior: el itinerario abierto queda guardado en la suya. */
private fun NavHostController.openMapTab() {
    navigate(RoamReadyDestination.Map.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Deja [route] como única pantalla de la pila (después de entrar, salir o seguir como visitante). */
private fun NavHostController.resetTo(route: String) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

/** Al entrar: a Explorar, o a Perfil si hay que cambiar una clave temporal. */
private fun NavHostController.finishAuthFlow(user: User) {
    resetTo(if (user.mustChangePassword) RoamReadyDestination.Profile.route else RoamReadyDestination.Explore.route)
}
