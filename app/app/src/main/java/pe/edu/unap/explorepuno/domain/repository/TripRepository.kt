package pe.edu.unap.explorepuno.domain.repository

import java.time.LocalDate
import pe.edu.unap.explorepuno.domain.model.Trip

/** Itinerarios del usuario en el servidor (I3, RF-07, RF-08). Cada cambio devuelve el itinerario actualizado. */
interface TripRepository {
    suspend fun list(): Result<List<Trip>>
    suspend fun get(id: Int): Result<Trip>
    /** Unas [notes] vacías se guardan como "sin notas". */
    suspend fun create(name: String, date: LocalDate, notes: String = ""): Result<Trip>
    suspend fun update(id: Int, name: String, date: LocalDate, notes: String): Result<Trip>
    suspend fun delete(id: Int): Result<Unit>
    suspend fun addStop(tripId: Int, placeId: Int, note: String? = null): Result<Trip>
    suspend fun reorder(tripId: Int, stopIds: List<Int>): Result<Trip>
    suspend fun setVisited(tripId: Int, stopId: Int, visited: Boolean): Result<Trip>
    suspend fun setNote(tripId: Int, stopId: Int, note: String): Result<Trip>
    suspend fun removeStop(tripId: Int, stopId: Int): Result<Trip>
}
