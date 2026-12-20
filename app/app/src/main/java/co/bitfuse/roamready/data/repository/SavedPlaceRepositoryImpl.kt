package co.bitfuse.roamready.data.repository

import co.bitfuse.roamready.core.common.dispatcher.IoDispatcher
import co.bitfuse.roamready.core.common.time.Clock
import co.bitfuse.roamready.core.database.dao.PlaceDao
import co.bitfuse.roamready.core.database.dao.SavedPlaceDao
import co.bitfuse.roamready.data.mapper.toDomain
import co.bitfuse.roamready.data.mapper.toSavedEntity
import co.bitfuse.roamready.domain.model.Place
import co.bitfuse.roamready.domain.repository.SavedPlaceRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SavedPlaceRepositoryImpl @Inject constructor(
    private val placeDao: PlaceDao,
    private val savedPlaceDao: SavedPlaceDao,
    private val clock: Clock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SavedPlaceRepository {
    override fun observeSavedPlaces(): Flow<List<Place>> =
        savedPlaceDao.observeSavedPlaces().map { places -> places.map { it.toDomain() } }

    override suspend fun savePlace(placeId: String) = withContext(ioDispatcher) {
        val place = requireNotNull(placeDao.getPlace(placeId)) {
            "Place must be cached before it can be saved: $placeId"
        }
        savedPlaceDao.upsert(place.toSavedEntity(clock.currentTimeMillis()))
    }

    override suspend fun unsavePlace(placeId: String) = withContext(ioDispatcher) {
        savedPlaceDao.delete(placeId)
    }
}
