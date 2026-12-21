package pe.edu.unap.explorepuno.data.repository

import androidx.room.withTransaction
import pe.edu.unap.explorepuno.core.common.dispatcher.IoDispatcher
import pe.edu.unap.explorepuno.core.common.time.Clock
import pe.edu.unap.explorepuno.core.database.RoamReadyDatabase
import pe.edu.unap.explorepuno.core.database.dao.CityDao
import pe.edu.unap.explorepuno.core.database.dao.PlaceDao
import pe.edu.unap.explorepuno.core.database.dao.SavedPlaceDao
import pe.edu.unap.explorepuno.core.database.dao.SyncDao
import pe.edu.unap.explorepuno.core.database.entity.SyncLogEntity
import pe.edu.unap.explorepuno.core.datastore.RoamReadyPreferencesDataSource
import pe.edu.unap.explorepuno.core.datastore.SyncPreferences
import pe.edu.unap.explorepuno.core.network.NetworkMonitor
import pe.edu.unap.explorepuno.core.network.OfflineException
import pe.edu.unap.explorepuno.core.network.TravelApiService
import pe.edu.unap.explorepuno.data.mapper.toDomain
import pe.edu.unap.explorepuno.data.mapper.toEntity
import pe.edu.unap.explorepuno.domain.model.CachePolicy
import pe.edu.unap.explorepuno.domain.model.SyncLog
import pe.edu.unap.explorepuno.domain.model.SyncState
import pe.edu.unap.explorepuno.domain.repository.SyncRepository
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SyncRepositoryImpl @Inject constructor(
    private val database: RoamReadyDatabase,
    private val cityDao: CityDao,
    private val placeDao: PlaceDao,
    private val savedPlaceDao: SavedPlaceDao,
    private val syncDao: SyncDao,
    private val api: TravelApiService,
    private val networkMonitor: NetworkMonitor,
    private val preferences: RoamReadyPreferencesDataSource,
    private val clock: Clock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SyncRepository {
    private val isSyncing = MutableStateFlow(false)

    override fun observeSyncState(): Flow<SyncState> {
        val connection = combine(
            networkMonitor.isOnline,
            isSyncing,
            preferences.syncPreferences,
        ) { isOnline, syncing, metadata -> ConnectionState(isOnline, syncing, metadata) }

        val cache = combine(
            cityDao.observeCount(),
            placeDao.observeCount(),
            savedPlaceDao.observeCount(),
            cityDao.observeLatestUpdate(),
            placeDao.observeLatestUpdate(),
        ) { cityCount, placeCount, savedCount, cityUpdated, placeUpdated ->
            CacheMetrics(
                cityCount = cityCount,
                placeCount = placeCount,
                savedCount = savedCount,
                latestUpdate = listOfNotNull(cityUpdated, placeUpdated).maxOrNull(),
            )
        }

        return combine(connection, cache, preferences.settings) { state, metrics, settings ->
            val hasCache = metrics.cityCount + metrics.placeCount > 0
            SyncState(
                isOnline = state.isOnline,
                isSyncing = state.isSyncing,
                lastSuccessfulSync = state.metadata.lastSuccessfulSync,
                lastFailedSync = state.metadata.lastFailedSync,
                cacheStatus = CachePolicy(settings.cacheExpirationMillis).statusFor(
                    lastUpdated = metrics.latestUpdate,
                    now = clock.currentTimeMillis(),
                    hasData = hasCache,
                ),
                cachedCitiesCount = metrics.cityCount,
                cachedPlacesCount = metrics.placeCount,
                savedPlacesCount = metrics.savedCount,
            )
        }
    }

    override fun observeSyncLogs(): Flow<List<SyncLog>> =
        syncDao.observeLogs().map { logs -> logs.map { it.toDomain() } }

    override suspend fun syncAll(): Result<Unit> = withContext(ioDispatcher) {
        if (!isSyncing.compareAndSet(expect = false, update = true)) {
            return@withContext Result.failure(IllegalStateException("Ya hay una sincronización en curso"))
        }
        try {
            if (!networkMonitor.isOnline.first()) throw OfflineException()
            val cachedAt = clock.currentTimeMillis()
            val cities = api.getCities()
            val places = coroutineScope {
                cities.map { city -> async { api.getPlaces(city.id) } }.awaitAll().flatten()
            }
            database.withTransaction {
                placeDao.deleteAll()
                cityDao.deleteAll()
                cityDao.upsertCities(cities.map { it.toEntity(cachedAt) })
                placeDao.upsertPlaces(places.map { it.toEntity(cachedAt) })
            }
            preferences.recordSuccessfulSync(clock.currentTimeMillis())
            syncDao.insertLog(
                SyncLogEntity(
                    timestamp = clock.currentTimeMillis(),
                    operation = "SYNC_ALL",
                    isSuccess = true,
                    message = "Se descargaron ${cities.size} ciudades y ${places.size} lugares",
                ),
            )
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            preferences.recordFailedSync(clock.currentTimeMillis())
            syncDao.insertLog(
                SyncLogEntity(
                    timestamp = clock.currentTimeMillis(),
                    operation = "SYNC_ALL",
                    isSuccess = false,
                    message = throwable.message ?: "Error desconocido al sincronizar",
                ),
            )
            Result.failure(throwable)
        } finally {
            isSyncing.value = false
        }
    }

    override suspend fun clearCache() = withContext(ioDispatcher) {
        database.withTransaction {
            placeDao.deleteAll()
            cityDao.deleteAll()
        }
        syncDao.insertLog(
            SyncLogEntity(
                timestamp = clock.currentTimeMillis(),
                operation = "CLEAR_CACHE",
                isSuccess = true,
                message = "Se borró la caché de ciudades y lugares; tus datos locales se conservan",
            ),
        )
    }

    private data class ConnectionState(
        val isOnline: Boolean,
        val isSyncing: Boolean,
        val metadata: SyncPreferences,
    )

    private data class CacheMetrics(
        val cityCount: Int,
        val placeCount: Int,
        val savedCount: Int,
        val latestUpdate: Long?,
    )
}
