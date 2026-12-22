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
    val visitedCount: Int = stops.count { it.visited },
    /** Foto de la primera parada que tenga una; null si ninguna tiene. */
    val coverUrl: String? = null,
)
