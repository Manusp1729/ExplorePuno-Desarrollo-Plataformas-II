package pe.edu.unap.explorepuno.domain.model

import java.time.LocalDate

// Itinerarios de I3 guardados en el servidor (tabla itinerarios). Se llaman "Trip" en el código
// y se muestran como "Itinerario" en la app.

data class TripStop(
    val id: Int,
    val order: Int,
    val note: String?,
    val visited: Boolean,
    /** false si el administrador ocultó el lugar después de agregarlo. */
    val published: Boolean,
    val place: CatalogPlace,
)

data class Trip(
    val id: Int,
    val name: String,
    val date: LocalDate,
    val notes: String?,
    val stopCount: Int,
    /** Vacía en la lista de la agenda; completa al abrir un itinerario. */
    val stops: List<TripStop> = emptyList(),
)

/**
 * Resumen del itinerario calculado solo con datos reales: los distritos de sus paradas, cuántas se
 * visitaron y la distancia **en línea recta** entre paradas seguidas (con las coordenadas guardadas).
 * No es la distancia por carretera ni una duración: no tenemos un servicio de rutas para calcularlas.
 */
data class TripSummary(
    val districts: List<String>,
    val visitedCount: Int,
    /** legsMeters[i] = de la parada i a la i+1; null si a alguna de las dos le faltan coordenadas. */
    val legsMeters: List<Double?>,
    /** Suma de los tramos, o null si falta alguno (no se muestra un total incompleto). */
    val straightLineMeters: Double?,
)

fun Trip.summary(): TripSummary {
    val points = stops.map { it.place.geoPointOrNull() }
    val legs = points.zipWithNext { a, b -> if (a != null && b != null) Geo.distanceMeters(a, b) else null }
    val total = if (legs.isNotEmpty() && legs.all { it != null }) legs.sumOf { it ?: 0.0 } else null
    return TripSummary(
        districts = stops.mapNotNull { it.place.district }.distinct(),
        visitedCount = stops.count { it.visited },
        legsMeters = legs,
        straightLineMeters = total,
    )
}
