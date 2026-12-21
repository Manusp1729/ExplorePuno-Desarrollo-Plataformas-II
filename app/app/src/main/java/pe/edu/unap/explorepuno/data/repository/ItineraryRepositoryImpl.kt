package pe.edu.unap.explorepuno.data.repository

import pe.edu.unap.explorepuno.core.common.dispatcher.IoDispatcher
import pe.edu.unap.explorepuno.core.common.time.Clock
import pe.edu.unap.explorepuno.core.database.dao.ItineraryDao
import pe.edu.unap.explorepuno.core.database.dao.SavedPlaceDao
import pe.edu.unap.explorepuno.core.database.entity.ItineraryEntity
import pe.edu.unap.explorepuno.data.mapper.toDomain
import pe.edu.unap.explorepuno.data.mapper.toItineraryEntity
import pe.edu.unap.explorepuno.domain.model.Itinerary
import pe.edu.unap.explorepuno.domain.repository.ItineraryRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

class ItineraryRepositoryImpl @Inject constructor(
    private val itineraryDao: ItineraryDao,
    private val savedPlaceDao: SavedPlaceDao,
    private val clock: Clock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ItineraryRepository {
    override fun observeItineraries(): Flow<List<Itinerary>> = combine(
        itineraryDao.observeItineraries(),
        itineraryDao.observeAllItineraryPlaces(),
    ) { itineraries, places ->
        itineraries.map { itinerary ->
            Itinerary(
                id = itinerary.id,
                title = itinerary.title,
                cityId = itinerary.cityId,
                places = places.filter { it.itineraryId == itinerary.id }.map { it.toDomain() },
            )
        }
    }

    override fun observeItinerary(itineraryId: String): Flow<Itinerary?> = combine(
        itineraryDao.observeItinerary(itineraryId),
        itineraryDao.observeItineraryPlaces(itineraryId),
    ) { itinerary, places ->
        itinerary?.let {
            Itinerary(it.id, it.title, it.cityId, places.map { place -> place.toDomain() })
        }
    }

    override suspend fun createItinerary(id: String, title: String, cityId: String) =
        withContext(ioDispatcher) {
            itineraryDao.upsertItinerary(
                ItineraryEntity(id, title.trim(), cityId, clock.currentTimeMillis()),
            )
        }

    override suspend fun addPlace(itineraryId: String, placeId: String) = withContext(ioDispatcher) {
        val savedPlace = requireNotNull(savedPlaceDao.getSavedPlace(placeId)) {
            "Solo puedes agregar lugares guardados a un itinerario: $placeId"
        }
        val position = (itineraryDao.maxPosition(itineraryId) ?: -1) + 1
        itineraryDao.upsertItineraryPlace(
            savedPlace.toItineraryEntity(itineraryId, position, clock.currentTimeMillis()),
        )
    }

    override suspend fun removePlace(itineraryId: String, placeId: String) =
        withContext(ioDispatcher) { itineraryDao.removePlace(itineraryId, placeId) }

    override suspend fun markVisited(itineraryId: String, placeId: String, isVisited: Boolean) =
        withContext(ioDispatcher) { itineraryDao.setVisited(itineraryId, placeId, isVisited) }
}
