package pe.edu.unap.explorepuno.core.testing

import java.time.LocalDate
import pe.edu.unap.explorepuno.core.location.LocationProvider
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.domain.model.LocationResult
import pe.edu.unap.explorepuno.domain.model.Trip
import pe.edu.unap.explorepuno.domain.model.TripStop
import pe.edu.unap.explorepuno.domain.repository.TripRepository

class FakeLocationProvider(
    var permission: Boolean = false,
    var result: LocationResult = LocationResult.NoSignal,
) : LocationProvider {
    var calls = 0
    override fun hasPermission() = permission
    override suspend fun currentLocation(): LocationResult {
        calls++
        return result
    }
}

fun tripStop(id: Int, order: Int, placeId: Int = id * 10) =
    TripStop(id = id, order = order, note = null, visited = false, published = true, place = catalogPlace(placeId))

/** Itinerarios en memoria que se comportan como el servidor (orden 1..n, sin repetir lugares). */
class FakeTripRepository : TripRepository {
    val trips = mutableMapOf(
        1 to Trip(1, "Fin de semana", LocalDate.of(2027, 1, 16), null, 3, listOf(tripStop(1, 1), tripStop(2, 2), tripStop(3, 3))),
    )
    var failNext: ApiException? = null
    private var nextStopId = 100
    val reorders = mutableListOf<List<Int>>()

    private fun <T> result(block: () -> T): Result<T> {
        failNext?.let { failNext = null; return Result.failure(it) }
        return runCatching(block)
    }

    private fun save(trip: Trip): Trip {
        val renumbered = trip.stops.mapIndexed { i, s -> s.copy(order = i + 1) }
        return trip.copy(stops = renumbered, stopCount = renumbered.size, visitedCount = renumbered.count { it.visited }).also { trips[it.id] = it }
    }

    private fun find(id: Int) = trips[id] ?: throw ApiException.Http(404, "NO_ENCONTRADO", "Itinerario no encontrado")

    override suspend fun list() = result { trips.values.map { it.copy(stops = emptyList()) } }
    override suspend fun get(id: Int) = runCatching { find(id) }
    override suspend fun create(name: String, date: LocalDate, notes: String) = result {
        val id = (trips.keys.maxOrNull() ?: 0) + 1
        save(Trip(id, name.trim(), date, notes.trim().ifEmpty { null }, 0))
    }
    override suspend fun update(id: Int, name: String, date: LocalDate, notes: String) =
        result { save(find(id).copy(name = name, date = date, notes = notes.trim().ifEmpty { null })) }
    override suspend fun delete(id: Int) = result { trips.remove(id); Unit }
    override suspend fun addStop(tripId: Int, placeId: Int, note: String?) = result {
        val trip = find(tripId)
        if (trip.stops.any { it.place.id == placeId }) throw ApiException.Http(409, "PARADA_REPETIDA", "Ese lugar ya está en el itinerario")
        save(trip.copy(stops = trip.stops + tripStop(nextStopId++, trip.stops.size + 1, placeId).copy(note = note)))
    }
    override suspend fun reorder(tripId: Int, stopIds: List<Int>) = result {
        reorders += stopIds
        val trip = find(tripId)
        save(trip.copy(stops = stopIds.map { id -> trip.stops.first { it.id == id } }))
    }
    override suspend fun setVisited(tripId: Int, stopId: Int, visited: Boolean) = result {
        val trip = find(tripId)
        save(trip.copy(stops = trip.stops.map { if (it.id == stopId) it.copy(visited = visited) else it }))
    }
    override suspend fun setNote(tripId: Int, stopId: Int, note: String) = result {
        val trip = find(tripId)
        save(trip.copy(stops = trip.stops.map { if (it.id == stopId) it.copy(note = note.trim().ifEmpty { null }) else it }))
    }
    override suspend fun removeStop(tripId: Int, stopId: Int) = result {
        val trip = find(tripId)
        save(trip.copy(stops = trip.stops.filterNot { it.id == stopId }))
    }
}
