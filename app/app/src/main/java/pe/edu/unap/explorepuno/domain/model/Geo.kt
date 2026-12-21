package pe.edu.unap.explorepuno.domain.model

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Un punto en el mapa (grados decimales). */
data class GeoPoint(val latitude: Double, val longitude: Double)

/** Resultado de pedir la posición actual al GPS (I3, RF-06, RNF-06). */
sealed interface LocationResult {
    data class Found(val point: GeoPoint) : LocationResult

    /** La persona no dio permiso de ubicación. */
    data object PermissionDenied : LocationResult

    /** El GPS y la ubicación por red están apagados. */
    data object Disabled : LocationResult

    /** Hay permiso, pero no llegó una posición a tiempo (sin señal). */
    data object NoSignal : LocationResult
}

object Geo {
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    /** Distancia en línea recta (fórmula de Haversine), en metros. */
    fun distanceMeters(from: GeoPoint, to: GeoPoint): Double {
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)
        val dLat = lat2 - lat1
        val dLon = Math.toRadians(to.longitude - from.longitude)
        val a = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    /** "850 m" o "12.4 km" (en Perú el decimal se escribe con punto). */
    fun formatDistance(meters: Double): String = if (meters < 1000) {
        "${meters.toInt()} m"
    } else {
        String.format(java.util.Locale.forLanguageTag("es-PE"), "%.1f km", meters / 1000)
    }

    /** Centro de la ciudad de Puno: vista inicial del mapa sin ubicación. */
    val PUNO_CENTER = GeoPoint(-15.8402, -70.0219)
}

fun CatalogPlace.geoPointOrNull(): GeoPoint? {
    val lat = latitude ?: return null
    val lon = longitude ?: return null
    return GeoPoint(lat, lon)
}
