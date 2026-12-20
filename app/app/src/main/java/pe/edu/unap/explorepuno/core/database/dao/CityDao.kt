package pe.edu.unap.explorepuno.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import pe.edu.unap.explorepuno.core.database.entity.CityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CityDao {
    @Query("SELECT * FROM cities ORDER BY name")
    fun observeCities(): Flow<List<CityEntity>>

    @Query("SELECT * FROM cities WHERE id = :cityId")
    fun observeCity(cityId: String): Flow<CityEntity?>

    @Query("SELECT COUNT(*) FROM cities")
    fun observeCount(): Flow<Int>

    @Query("SELECT MAX(lastUpdated) FROM cities")
    fun observeLatestUpdate(): Flow<Long?>

    @Query("SELECT COUNT(*) FROM cities")
    suspend fun count(): Int

    @Upsert
    suspend fun upsertCities(cities: List<CityEntity>)

    @Upsert
    suspend fun upsertCity(city: CityEntity)

    @Query("DELETE FROM cities")
    suspend fun deleteAll()
}
