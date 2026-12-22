package pe.edu.unap.explorepuno.domain.repository

import java.time.LocalDate
import pe.edu.unap.explorepuno.domain.model.Trip

/** Itinerarios del usuario en el servidor (I3, RF-07, RF-08). Cada cambio devuelve el itinerario actualizado. */
interface TripRepository {
    suspend fun list(): Result<List<Trip>>
    suspend fun get(id: Int): Result<Trip>
    suspend fun create(name: String, date: LocalDate, notes: String? = null): Result<Trip>
    /** [notes] en blanco borra las notas. */
    suspend fun update(id: Int, name: String, date: LocalDate, notes: String? = null): Result<Trip>
    suspend fun delete(id: Int): Result<Unit>
    suspend fun addStop(tripId: Int, placeId: Int): Result<Trip>
    suspend fun reorder(tripId: Int, stopIds: List<Int>): Result<Trip>
    suspend fun setVisited(tripId: Int, stopId: Int, visited: Boolean): Result<Trip>
    suspend fun removeStop(tripId: Int, stopId: Int): Result<Trip>
}
