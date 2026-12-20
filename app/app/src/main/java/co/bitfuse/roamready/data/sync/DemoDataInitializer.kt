package co.bitfuse.roamready.data.sync

import androidx.room.withTransaction
import co.bitfuse.roamready.core.common.dispatcher.IoDispatcher
import co.bitfuse.roamready.core.common.time.Clock
import co.bitfuse.roamready.core.database.RoamReadyDatabase
import co.bitfuse.roamready.core.datastore.RoamReadyPreferencesDataSource
import co.bitfuse.roamready.core.network.DemoTravelData
import co.bitfuse.roamready.data.mapper.toEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@Singleton
class DemoDataInitializer @Inject constructor(
    private val database: RoamReadyDatabase,
    private val preferences: RoamReadyPreferencesDataSource,
    private val clock: Clock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun seedIfFirstLaunch() = withContext(ioDispatcher) {
        if (!preferences.settings.first().isFirstLaunch) return@withContext
        if (database.cityDao().count() == 0) {
            seedCache(clock.currentTimeMillis())
        }
        preferences.setFirstLaunch(false)
    }

    /** Restores the portfolio demo to a deterministic state while retaining display preferences. */
    suspend fun resetDemoData() = withContext(ioDispatcher) {
        val cachedAt = clock.currentTimeMillis()
        database.withTransaction {
            database.itineraryDao().deleteAllItineraryPlaces()
            database.itineraryDao().deleteAllItineraries()
            database.savedPlaceDao().deleteAll()
            database.syncDao().deleteLogs()
            database.placeDao().deleteAll()
            database.cityDao().deleteAll()
            database.cityDao().upsertCities(DemoTravelData.cities.map { it.toEntity(cachedAt) })
            database.placeDao().upsertPlaces(DemoTravelData.places.map { it.toEntity(cachedAt) })
        }
        preferences.clearSyncMetadata()
        preferences.setFirstLaunch(false)
    }

    private suspend fun seedCache(cachedAt: Long) {
        database.withTransaction {
            database.cityDao().upsertCities(DemoTravelData.cities.map { it.toEntity(cachedAt) })
            database.placeDao().upsertPlaces(DemoTravelData.places.map { it.toEntity(cachedAt) })
        }
    }
}
