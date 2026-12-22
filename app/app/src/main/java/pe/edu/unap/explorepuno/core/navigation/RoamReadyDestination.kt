package pe.edu.unap.explorepuno.core.navigation

sealed class RoamReadyDestination(
    val route: String,
    val title: String,
) {
    // Pestañas de la barra inferior (boceto P-00).
    data object Explore : RoamReadyDestination("explorar", "Explorar")
    data object Map : RoamReadyDestination("mapa", "Mapa")
    data object Itinerary : RoamReadyDestination("itinerarios", "Itinerarios")
    data object Saved : RoamReadyDestination("favoritos", "Favoritos")
    data object Profile : RoamReadyDestination("perfil", "Perfil")

    // Sesión (I1).
    data object Login : RoamReadyDestination("login", "Iniciar sesión")
    data object Register : RoamReadyDestination("registro", "Crear cuenta")

    // Otras pantallas.
    data object MyBusinesses : RoamReadyDestination("mis_negocios", "Mis negocios")
    data object Admin : RoamReadyDestination("administracion", "Administración")
    data object SyncCenter : RoamReadyDestination("sincronizacion", "Caché y sincronización")
    data object Settings : RoamReadyDestination("ajustes", "Ajustes")
    data object CityDetail : RoamReadyDestination("city_detail/{cityId}", "Detalle") {
        fun route(cityId: String) = "city_detail/$cityId"
    }
    data object Places : RoamReadyDestination("places/{cityId}", "Lugares") {
        fun route(cityId: String) = "places/$cityId"
    }

    // Catálogo (I2).
    data object PlaceDetail : RoamReadyDestination("lugar/{placeId}", "Ficha del lugar") {
        fun route(placeId: Int) = "lugar/$placeId"
    }

    // Itinerarios (I3).
    data object TripDetail : RoamReadyDestination("itinerario/{tripId}", "Itinerario") {
        fun route(tripId: Int) = "itinerario/$tripId"
    }
}

data class TopLevelDestination(
    val destination: RoamReadyDestination,
    val iconText: String,
)

val topLevelDestinations = listOf(
    TopLevelDestination(RoamReadyDestination.Explore, "⌂"),
    TopLevelDestination(RoamReadyDestination.Map, "◎"),
    TopLevelDestination(RoamReadyDestination.Itinerary, "▤"),
    TopLevelDestination(RoamReadyDestination.Saved, "★"),
    TopLevelDestination(RoamReadyDestination.Profile, "☺"),
)

/** Pantallas sin barra inferior: el formulario de sesión ocupa toda la pantalla. */
val authRoutes = setOf(RoamReadyDestination.Login.route, RoamReadyDestination.Register.route)

private val allDestinations = topLevelDestinations.map { it.destination } + listOf(
    RoamReadyDestination.Login,
    RoamReadyDestination.Register,
    RoamReadyDestination.MyBusinesses,
    RoamReadyDestination.Admin,
    RoamReadyDestination.SyncCenter,
    RoamReadyDestination.Settings,
    RoamReadyDestination.CityDetail,
    RoamReadyDestination.Places,
    RoamReadyDestination.PlaceDetail,
    RoamReadyDestination.TripDetail,
)

fun titleFor(route: String?): String =
    allDestinations.firstOrNull { it.route == route }?.title ?: RoamReadyDestination.Explore.title
