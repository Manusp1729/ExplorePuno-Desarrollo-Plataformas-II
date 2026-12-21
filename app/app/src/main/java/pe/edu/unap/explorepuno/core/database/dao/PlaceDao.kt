package pe.edu.unap.explorepuno.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import pe.edu.unap.explorepuno.core.database.entity.PlaceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaceDao {
    @Query("SELECT * FROM places WHERE cityId = :cityId ORDER BY rating DESC, name")
    fun observePlaces(cityId: String): Flow<List<PlaceEntity>>

    @Query("SELECT * FROM places ORDER BY name")
    fun observeAllPlaces(): Flow<List<PlaceEntity>>

    @Query("SELECT * FROM places WHERE id = :placeId")
    fun observePlace(placeId: String): Flow<PlaceEntity?>

    @Query("SELECT * FROM places WHERE id = :placeId")
    suspend fun getPlace(placeId: String): PlaceEntity?

    @Query("SELECT COUNT(*) FROM places")
    fun observeCount(): Flow<Int>

    @Query("SELECT MAX(lastUpdated) FROM places")
    fun observeLatestUpdate(): Flow<Long?>

    @Upsert
    suspend fun upsertPlaces(places: List<PlaceEntity>)

    @Query("DELETE FROM places WHERE cityId = :cityId")
    suspend fun deleteForCity(cityId: String)

    @Query("DELETE FROM places")
    suspend fun deleteAll()
}
