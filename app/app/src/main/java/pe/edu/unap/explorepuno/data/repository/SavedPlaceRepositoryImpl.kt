package pe.edu.unap.explorepuno.data.repository

import pe.edu.unap.explorepuno.core.common.dispatcher.IoDispatcher
import pe.edu.unap.explorepuno.core.common.time.Clock
import pe.edu.unap.explorepuno.core.database.dao.PlaceDao
import pe.edu.unap.explorepuno.core.database.dao.SavedPlaceDao
import pe.edu.unap.explorepuno.data.mapper.toDomain
import pe.edu.unap.explorepuno.data.mapper.toSavedEntity
import pe.edu.unap.explorepuno.domain.model.Place
import pe.edu.unap.explorepuno.domain.repository.SavedPlaceRepository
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
            "El lugar debe estar descargado antes de guardarlo: $placeId"
        }
        savedPlaceDao.upsert(place.toSavedEntity(clock.currentTimeMillis()))
    }

    override suspend fun unsavePlace(placeId: String) = withContext(ioDispatcher) {
        savedPlaceDao.delete(placeId)
    }
}
