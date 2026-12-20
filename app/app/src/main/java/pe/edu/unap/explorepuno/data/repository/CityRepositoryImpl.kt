package pe.edu.unap.explorepuno.data.repository

import androidx.room.withTransaction
import pe.edu.unap.explorepuno.core.common.dispatcher.IoDispatcher
import pe.edu.unap.explorepuno.core.common.time.Clock
import pe.edu.unap.explorepuno.core.database.RoamReadyDatabase
import pe.edu.unap.explorepuno.core.database.dao.CityDao
import pe.edu.unap.explorepuno.core.datastore.RoamReadyPreferencesDataSource
import pe.edu.unap.explorepuno.core.network.NetworkMonitor
import pe.edu.unap.explorepuno.core.network.OfflineException
import pe.edu.unap.explorepuno.core.network.TravelApiService
import pe.edu.unap.explorepuno.data.mapper.toDomain
import pe.edu.unap.explorepuno.data.mapper.toEntity
import pe.edu.unap.explorepuno.domain.model.CachePolicy
import pe.edu.unap.explorepuno.domain.model.City
import pe.edu.unap.explorepuno.domain.repository.CityRepository
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class CityRepositoryImpl @Inject constructor(
    private val database: RoamReadyDatabase,
    private val cityDao: CityDao,
    private val api: TravelApiService,
    private val networkMonitor: NetworkMonitor,
    private val preferences: RoamReadyPreferencesDataSource,
    private val clock: Clock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : CityRepository {
    override fun observeCities(): Flow<List<City>> = combine(
        cityDao.observeCities(),
        preferences.settings,
    ) { entities, settings ->
        val now = clock.currentTimeMillis()
        val policy = CachePolicy(settings.cacheExpirationMillis)
        entities.map { it.toDomain(policy, now) }
    }

    override fun observeCity(cityId: String): Flow<City?> = combine(
        cityDao.observeCity(cityId),
        preferences.settings,
    ) { entity, settings ->
        entity?.toDomain(
            cachePolicy = CachePolicy(settings.cacheExpirationMillis),
            now = clock.currentTimeMillis(),
        )
    }

    override suspend fun refreshCities(): Result<Unit> = refresh {
        val cachedAt = clock.currentTimeMillis()
        val entities = api.getCities().map { it.toEntity(cachedAt) }
        database.withTransaction {
            cityDao.deleteAll()
            cityDao.upsertCities(entities)
        }
    }

    override suspend fun refreshCity(cityId: String): Result<Unit> = refresh {
        cityDao.upsertCity(api.getCityDetails(cityId).toEntity(clock.currentTimeMillis()))
    }

    private suspend fun refresh(block: suspend () -> Unit): Result<Unit> = withContext(ioDispatcher) {
        try {
            if (!networkMonitor.isOnline.first()) throw OfflineException()
            block()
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
