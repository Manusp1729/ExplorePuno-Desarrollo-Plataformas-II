package co.bitfuse.roamready.domain.repository

import co.bitfuse.roamready.domain.model.City
import kotlinx.coroutines.flow.Flow

interface CityRepository {
    fun observeCities(): Flow<List<City>>
    fun observeCity(cityId: String): Flow<City?>
    suspend fun refreshCities(): Result<Unit>
    suspend fun refreshCity(cityId: String): Result<Unit>
}
