package pe.edu.unap.explorepuno.core.navegacion

import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import kotlin.reflect.KClass
import kotlinx.serialization.Serializable

/*
 * Todos los destinos de la app en un solo lugar (patrón del curso: rutas tipadas con @Serializable).
 * Un `data object` es una pantalla sin datos; una `data class` lleva el ID que la pantalla necesita.
 * Se pasa solo el ID: la pantalla de destino pide el resto al servidor con su ViewModel.
 */

// Pestañas de la barra inferior.
@Serializable data object Explorar
@Serializable data object Mapa
@Serializable data object Itinerarios
@Serializable data object Favoritos
@Serializable data object Perfil

// Sesión (I1).
@Serializable data object IniciarSesion
@Serializable data object Registro

// Catálogo y negocios (I2).
@Serializable data class DetalleLugar(val lugarId: Int)
@Serializable data object MisNegocios

// Itinerarios (I3).
@Serializable data class DetalleItinerario(val itinerarioId: Int)

// Administración (módulo 8).
@Serializable data object Administracion

/** Una pestaña de la barra inferior: su destino, el texto y un ícono sencillo. */
data class Pestana(val ruta: Any, val titulo: String, val icono: String)

val pestanas = listOf(
    Pestana(Explorar, "Explorar", "⌂"),
    Pestana(Mapa, "Mapa", "◎"),
    Pestana(Itinerarios, "Itinerarios", "▤"),
    Pestana(Favoritos, "Favoritos", "★"),
    Pestana(Perfil, "Perfil", "☺"),
)

/** Título de la barra superior según la pantalla actual. */
private val titulos: List<Pair<KClass<*>, String>> = listOf(
    Explorar::class to "Explorar",
    Mapa::class to "Mapa",
    Itinerarios::class to "Itinerarios",
    Favoritos::class to "Favoritos",
    Perfil::class to "Perfil",
    IniciarSesion::class to "Iniciar sesión",
    Registro::class to "Crear cuenta",
    DetalleLugar::class to "Ficha del lugar",
    MisNegocios::class to "Mis negocios",
    DetalleItinerario::class to "Itinerario",
    Administracion::class to "Administración",
)

fun tituloDe(destino: NavDestination?): String =
    titulos.firstOrNull { (ruta, _) -> destino?.hasRoute(ruta) == true }?.second ?: "ExplorePuno"

/** La pestaña que corresponde a la pantalla actual, o null en pantallas internas (ficha, itinerario…). */
fun pestanaDe(destino: NavDestination?): Pestana? =
    pestanas.firstOrNull { destino?.hasRoute(it.ruta::class) == true }

/** Login y Registro ocupan toda la pantalla, sin barra inferior. */
fun esPantallaDeSesion(destino: NavDestination?): Boolean =
    destino?.hasRoute(IniciarSesion::class) == true || destino?.hasRoute(Registro::class) == true
