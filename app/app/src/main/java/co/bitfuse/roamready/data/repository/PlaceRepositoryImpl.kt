package co.bitfuse.roamready.data.repository

import androidx.room.withTransaction
import co.bitfuse.roamready.core.common.dispatcher.IoDispatcher
import co.bitfuse.roamready.core.common.time.Clock
import co.bitfuse.roamready.core.database.RoamReadyDatabase
import co.bitfuse.roamready.core.database.dao.PlaceDao
import co.bitfuse.roamready.core.database.dao.SavedPlaceDao
import co.bitfuse.roamready.core.datastore.RoamReadyPreferencesDataSource
import co.bitfuse.roamready.core.network.NetworkMonitor
import co.bitfuse.roamready.core.network.OfflineException
import co.bitfuse.roamready.core.network.TravelApiService
import co.bitfuse.roamready.data.mapper.toDomain
import co.bitfuse.roamready.data.mapper.toEntity
import co.bitfuse.roamready.domain.model.Place
import co.bitfuse.roamready.domain.repository.PlaceRepository
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class PlaceRepositoryImpl @Inject constructor(
    private val database: RoamReadyDatabase,
    private val placeDao: PlaceDao,
    private val savedPlaceDao: SavedPlaceDao,
    private val api: TravelApiService,
    private val networkMonitor: NetworkMonitor,
    private val preferences: RoamReadyPreferencesDataSource,
    private val clock: Clock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : PlaceRepository {
    override fun observePlaces(cityId: String): Flow<List<Place>> = combine(
        placeDao.observePlaces(cityId),
        savedPlaceDao.observeSavedPlaceIds(),
    ) { places, savedIds ->
        val saved = savedIds.toSet()
        places.map { it.toDomain(it.id in saved) }
    }

    override fun observePlace(placeId: String): Flow<Place?> = combine(
        placeDao.observePlace(placeId),
        savedPlaceDao.observeSavedPlaceIds(),
    ) { place, savedIds ->
        place?.toDomain(place.id in savedIds)
    }

    override suspend fun refreshPlaces(cityId: String): Result<Unit> = withContext(ioDispatcher) {
        try {
            if (!networkMonitor.isOnline.first()) throw OfflineException()
            val cachedAt = clock.currentTimeMillis()
            val places = api.getPlaces(cityId).map { it.toEntity(cachedAt) }
            database.withTransaction {
                placeDao.deleteForCity(cityId)
                placeDao.upsertPlaces(places)
            }
            preferences.recordSuccessfulSync(clock.currentTimeMillis())
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            preferences.recordFailedSync(clock.currentTimeMillis())
            Result.failure(throwable)
        }
    }
}
