package pe.edu.unap.explorepuno.core.navegacion

import androidx.annotation.DrawableRes
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import kotlin.reflect.KClass
import kotlinx.serialization.Serializable
import pe.edu.unap.explorepuno.R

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

// Mapa e itinerarios (I3).
/** El mismo mapa de la pestaña Mapa, centrado en un lugar (se abre con «Ver ubicación» desde la ficha). */
@Serializable data class UbicacionLugar(val lugarId: Int)
@Serializable data class DetalleItinerario(val itinerarioId: Int)
/** El mismo mapa, con solo las paradas del itinerario numeradas en orden («Ver en el mapa» del detalle). */
@Serializable data class MapaItinerario(val itinerarioId: Int)

// Administración (módulo 8).
@Serializable data object Administracion

/** Una pestaña de la barra inferior: su destino, el texto y su ícono (res/drawable/ic_nav_*). */
data class Pestana(val ruta: Any, val titulo: String, @param:DrawableRes val icono: Int)

val pestanas = listOf(
    Pestana(Explorar, "Explorar", R.drawable.ic_nav_explorar),
    Pestana(Mapa, "Mapa", R.drawable.ic_nav_mapa),
    Pestana(Itinerarios, "Itinerarios", R.drawable.ic_nav_itinerarios),
    Pestana(Favoritos, "Favoritos", R.drawable.ic_nav_favoritos),
    Pestana(Perfil, "Perfil", R.drawable.ic_nav_perfil),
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
    UbicacionLugar::class to "Ubicación en el mapa",
    DetalleItinerario::class to "Itinerario",
    MapaItinerario::class to "Recorrido en el mapa",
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
