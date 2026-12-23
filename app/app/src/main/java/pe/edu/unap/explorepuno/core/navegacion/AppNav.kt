package pe.edu.unap.explorepuno.core.navegacion

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.coroutines.flow.first
import pe.edu.unap.explorepuno.core.designsystem.component.LoadingState
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.model.User
import pe.edu.unap.explorepuno.feature.administracion.AdminRoute
import pe.edu.unap.explorepuno.feature.autenticacion.LoginRoute
import pe.edu.unap.explorepuno.feature.autenticacion.RegisterRoute
import pe.edu.unap.explorepuno.feature.negocios.MyBusinessesRoute
import pe.edu.unap.explorepuno.feature.catalogo.CatalogRoute
import pe.edu.unap.explorepuno.feature.favoritos.FavoritesRoute
import pe.edu.unap.explorepuno.feature.mapa.MapRoute
import pe.edu.unap.explorepuno.feature.detalle.PlaceDetailRoute
import pe.edu.unap.explorepuno.feature.perfil.ProfileRoute
import pe.edu.unap.explorepuno.feature.itinerarios.TripDetailRoute
import pe.edu.unap.explorepuno.feature.itinerarios.TripsRoute

/**
 * Navegación de toda la app (patrón del curso: MainActivity → AppNav → NavHost → pantallas).
 *
 * - `navController` cambia de pantalla (`navigate`, `popBackStack`).
 * - `NavHost` muestra la pantalla de la ruta actual; cada `composable<Ruta>` dice qué dibujar.
 * - Las rutas están en `Rutas.kt`. El ViewModel de cada pantalla lee el ID de su ruta
 *   (`lugarId`, `itinerarioId`) desde su `SavedStateHandle`.
 *
 * Explorar es el inicio: un visitante puede ver el catálogo y el mapa sin cuenta (guía §5).
 * Si al abrir no hay sesión guardada se muestra Iniciar sesión encima, con "Seguir como visitante".
 */
@Composable
fun AppNav(
    sesion: SessionState,
    navController: NavHostController = rememberNavController(),
) {
    if (sesion == SessionState.Loading) {
        LoadingState(modifier = Modifier.fillMaxSize(), message = "Abriendo ExplorePuno…")
        return
    }

    // Solo al abrir la app: sin sesión guardada se ofrece entrar (una sola vez, no al girar la pantalla).
    var loginOfrecido by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!loginOfrecido && sesion is SessionState.Guest) {
            navController.currentBackStackEntryFlow.first() // espera a que el NavHost esté listo
            navController.navigate(IniciarSesion)
        }
        loginOfrecido = true
    }

    val entradaActual by navController.currentBackStackEntryAsState()
    val destino = entradaActual?.destination
    val pestanaActual = pestanaDe(destino)
    val puedeVolver = pestanaActual == null && navController.previousBackStackEntry != null
    // Iniciar sesión como portada (al abrir sin sesión o tras cerrarla: debajo solo está Explorar) llega hasta
    // arriba, sin barra. Si se abrió desde una acción que pide cuenta (guardar, reseñar…), conserva «volver».
    val anterior = navController.previousBackStackEntry?.destination
    val esPortada = destino?.hasRoute(IniciarSesion::class) == true && (anterior == null || anterior.hasRoute(Explorar::class))
    val mostrarBarraSuperior = !esPortada

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = if (mostrarBarraSuperior) ScaffoldDefaults.contentWindowInsets else WindowInsets.navigationBars,
        topBar = {
            if (mostrarBarraSuperior) {
                BarraSuperior(
                    titulo = tituloDe(destino),
                    puedeVolver = puedeVolver,
                    alVolver = navController::navigateUp,
                )
            }
        },
        bottomBar = {
            if (!esPantallaDeSesion(destino)) {
                BarraNavegacion(pestanaActual = pestanaActual, alElegir = navController::irAPestana)
            }
        },
    ) { margenes ->
        NavHost(
            navController = navController,
            startDestination = Explorar,
            modifier = Modifier.padding(margenes).consumeWindowInsets(margenes),
        ) {
            // ---------- Sesión (I1)
            composable<IniciarSesion> {
                LoginRoute(
                    onSignedIn = navController::terminarIngreso,
                    onContinueAsGuest = { navController.volverAlInicio(Explorar) },
                    onOpenRegister = { navController.navigate(Registro) },
                )
            }
            composable<Registro> {
                RegisterRoute(
                    onRegistered = navController::terminarIngreso,
                    onOpenLogin = {
                        if (!navController.popBackStack(IniciarSesion, inclusive = false)) {
                            navController.navigate(IniciarSesion)
                        }
                    },
                )
            }

            // ---------- Catálogo y negocios (I2)
            composable<Explorar> {
                CatalogRoute(onOpenPlace = { lugarId -> navController.navigate(DetalleLugar(lugarId)) })
            }
            composable<DetalleLugar> {
                PlaceDetailRoute(
                    onOpenLogin = { navController.navigate(IniciarSesion) },
                    onShowOnMap = { lugarId -> navController.navigate(UbicacionLugar(lugarId)) },
                )
            }
            composable<MisNegocios> { MyBusinessesRoute() }

            // ---------- Mapa e itinerarios (I3)
            composable<Mapa> {
                MapRoute(
                    onOpenPlace = { lugarId -> navController.navigate(DetalleLugar(lugarId)) },
                    onOpenLogin = { navController.navigate(IniciarSesion) },
                )
            }
            // «Ver ubicación» de la ficha: la misma pantalla de Mapa, centrada en el lugar. Su ViewModel lee
            // `lugarId` de la ruta. Desde la tarjeta del lugar se vuelve a la ficha que sigue debajo en la pila,
            // con su estado intacto; otro lugar del mapa abre su propia ficha.
            composable<UbicacionLugar> { entrada ->
                val lugarId = entrada.toRoute<UbicacionLugar>().lugarId
                MapRoute(
                    onOpenPlace = { id ->
                        if (id == lugarId && navController.previousBackStackEntry?.destination?.hasRoute(DetalleLugar::class) == true) {
                            navController.popBackStack()
                        } else {
                            navController.navigate(DetalleLugar(id))
                        }
                    },
                    onOpenLogin = { navController.navigate(IniciarSesion) },
                )
            }
            composable<Itinerarios> {
                TripsRoute(
                    onOpenTrip = { itinerarioId -> navController.navigate(DetalleItinerario(itinerarioId)) },
                    onOpenLogin = { navController.navigate(IniciarSesion) },
                )
            }
            composable<DetalleItinerario> {
                TripDetailRoute(
                    onDeleted = { navController.popBackStack() },
                    onOpenPlace = { lugarId -> navController.navigate(DetalleLugar(lugarId)) },
                    // «Agregar lugares» va a la pestaña Mapa; el itinerario abierto queda guardado en la suya.
                    onExplore = { navController.irAPestana(pestanas.first { it.ruta == Mapa }) },
                    onShowOnMap = { itinerarioId -> navController.navigate(MapaItinerario(itinerarioId)) },
                )
            }
            // Recorrido del itinerario: el mapa de la pestaña Mapa con solo sus paradas. Su ViewModel lee
            // `itinerarioId` de la ruta; la flecha atrás vuelve al detalle.
            composable<MapaItinerario> {
                MapRoute(
                    onOpenPlace = { lugarId -> navController.navigate(DetalleLugar(lugarId)) },
                    onOpenLogin = { navController.navigate(IniciarSesion) },
                )
            }

            // ---------- Favoritos y recomendaciones (I4)
            composable<Favoritos> {
                FavoritesRoute(
                    onOpenPlace = { lugarId -> navController.navigate(DetalleLugar(lugarId)) },
                    onOpenLogin = { navController.navigate(IniciarSesion) },
                )
            }

            // ---------- Perfil (I1) y administración (módulo 8)
            composable<Perfil> {
                ProfileRoute(
                    onOpenLogin = { navController.navigate(IniciarSesion) },
                    onOpenRegister = { navController.navigate(Registro) },
                    onOpenMyBusinesses = { navController.navigate(MisNegocios) },
                    onOpenAdmin = { navController.navigate(Administracion) },
                    onLoggedOut = { navController.volverAlInicio(IniciarSesion) },
                )
            }
            composable<Administracion> { AdminRoute() }
        }
    }
}

/**
 * Cambia de pestaña sin apilar pantallas repetidas. Si la pestaña ya está en la pila
 * (por ejemplo, Perfil debajo de Administración), vuelve a ella en lugar de abrirla otra vez.
 */
private fun NavHostController.irAPestana(pestana: Pestana) {
    if (popBackStack(pestana.ruta, inclusive = false)) return
    navigate(pestana.ruta) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Deja solo Explorar en la pila y abre [ruta] encima (o Explorar mismo). */
private fun NavHostController.volverAlInicio(ruta: Any) {
    navigate(ruta) {
        popUpTo(graph.findStartDestination().id) { inclusive = ruta == Explorar }
        launchSingleTop = true
    }
}

/** Al entrar: a Explorar, o a Perfil si hay que cambiar una clave temporal. */
private fun NavHostController.terminarIngreso(usuario: User) {
    volverAlInicio(if (usuario.mustChangePassword) Perfil else Explorar)
}
