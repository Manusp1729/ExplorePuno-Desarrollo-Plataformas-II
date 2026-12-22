package pe.edu.unap.explorepuno.data.repository

import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import pe.edu.unap.explorepuno.core.common.dispatcher.IoDispatcher
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.data.remote.api.ItinerariesApi
import pe.edu.unap.explorepuno.data.remote.dto.OrderBody
import pe.edu.unap.explorepuno.data.remote.dto.StopBody
import pe.edu.unap.explorepuno.data.remote.dto.StopUpdateBody
import pe.edu.unap.explorepuno.data.remote.dto.TripBody
import pe.edu.unap.explorepuno.data.remote.dto.TripDto
import pe.edu.unap.explorepuno.core.network.apiCall
import pe.edu.unap.explorepuno.data.mapper.toCatalogPlaceOrNull
import pe.edu.unap.explorepuno.domain.model.Trip
import pe.edu.unap.explorepuno.domain.model.TripStop
import pe.edu.unap.explorepuno.domain.repository.TripRepository

/** Itinerarios contra el backend de I3. No hay copia local: el servidor es la única fuente (CA-04). */
class TripRepositoryImpl @Inject constructor(
    private val api: ItinerariesApi,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : TripRepository {
    private suspend fun call(block: suspend () -> TripDto): Result<Trip> = withContext(ioDispatcher) {
        apiCall { block().toDomain() }
    }

    override suspend fun list(): Result<List<Trip>> = withContext(ioDispatcher) {
        apiCall { api.list().data.orEmpty().mapNotNull { runCatching { it.toDomain() }.getOrNull() } }
    }

    override suspend fun get(id: Int) = call { api.get(id) }

    override suspend fun create(name: String, date: LocalDate, notes: String) =
        call { api.create(TripBody(name = name.trim(), date = date.toString(), notes = notes.trim().ifEmpty { null })) }

    override suspend fun update(id: Int, name: String, date: LocalDate, notes: String) =
        call { api.update(id, TripBody(name = name.trim(), date = date.toString(), notes = notes.trim())) }

    override suspend fun delete(id: Int): Result<Unit> = withContext(ioDispatcher) {
        apiCall {
            val response = api.delete(id)
            if (!response.isSuccessful) throw retrofit2.HttpException(response)
        }
    }

    override suspend fun addStop(tripId: Int, placeId: Int, note: String?) = call { api.addStop(tripId, StopBody(placeId, note)) }

    override suspend fun reorder(tripId: Int, stopIds: List<Int>) = call { api.reorder(tripId, OrderBody(stopIds)) }

    override suspend fun setVisited(tripId: Int, stopId: Int, visited: Boolean) =
        call { api.updateStop(tripId, stopId, StopUpdateBody(visited = visited)) }

    override suspend fun setNote(tripId: Int, stopId: Int, note: String) =
        call { api.updateStop(tripId, stopId, StopUpdateBody(note = note.trim())) }

    override suspend fun removeStop(tripId: Int, stopId: Int) = call { api.removeStop(tripId, stopId) }
}

/** Un itinerario sin id, nombre o fecha válida es una respuesta inválida. */
fun TripDto.toDomain(): Trip {
    val id = id ?: throw ApiException.InvalidResponse()
    val name = name ?: throw ApiException.InvalidResponse()
    val date = runCatching { LocalDate.parse(date) }.getOrElse { throw ApiException.InvalidResponse() }
    val stops = stops.orEmpty().mapNotNull { stop ->
        val stopId = stop.id ?: return@mapNotNull null
        val place = stop.place?.toCatalogPlaceOrNull() ?: return@mapNotNull null
        TripStop(
            id = stopId,
            order = stop.order ?: 0,
            note = stop.note?.takeIf { it.isNotBlank() },
            visited = stop.visited ?: false,
            published = stop.published ?: true,
            place = place,
        )
    }.sortedBy { it.order }
    return Trip(
        id = id,
        name = name,
        date = date,
        notes = notes?.takeIf { it.isNotBlank() },
        stopCount = stopCount ?: stops.size,
        stops = stops,
        visitedCount = visitedCount ?: stops.count { it.visited },
        coverUrl = coverUrl,
    )
}
