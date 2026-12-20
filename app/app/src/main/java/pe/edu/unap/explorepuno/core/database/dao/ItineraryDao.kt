package pe.edu.unap.explorepuno.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import pe.edu.unap.explorepuno.core.database.entity.ItineraryEntity
import pe.edu.unap.explorepuno.core.database.entity.ItineraryPlaceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ItineraryDao {
    @Query("SELECT * FROM itineraries ORDER BY createdAt DESC")
    fun observeItineraries(): Flow<List<ItineraryEntity>>

    @Query("SELECT * FROM itineraries WHERE id = :itineraryId")
    fun observeItinerary(itineraryId: String): Flow<ItineraryEntity?>

    @Query("SELECT * FROM itinerary_places ORDER BY itineraryId, position")
    fun observeAllItineraryPlaces(): Flow<List<ItineraryPlaceEntity>>

    @Query("SELECT * FROM itinerary_places WHERE itineraryId = :itineraryId ORDER BY position")
    fun observeItineraryPlaces(itineraryId: String): Flow<List<ItineraryPlaceEntity>>

    @Query("SELECT MAX(position) FROM itinerary_places WHERE itineraryId = :itineraryId")
    suspend fun maxPosition(itineraryId: String): Int?

    @Upsert
    suspend fun upsertItinerary(itinerary: ItineraryEntity)

    @Upsert
    suspend fun upsertItineraryPlace(place: ItineraryPlaceEntity)

    @Query("DELETE FROM itinerary_places WHERE itineraryId = :itineraryId AND placeId = :placeId")
    suspend fun removePlace(itineraryId: String, placeId: String)

    @Query("UPDATE itinerary_places SET isVisited = :isVisited WHERE itineraryId = :itineraryId AND placeId = :placeId")
    suspend fun setVisited(itineraryId: String, placeId: String, isVisited: Boolean)

    @Query("DELETE FROM itineraries WHERE id = :itineraryId")
    suspend fun deleteItinerary(itineraryId: String)

    @Query("DELETE FROM itinerary_places WHERE itineraryId = :itineraryId")
    suspend fun deleteItineraryPlaces(itineraryId: String)

    @Query("DELETE FROM itinerary_places")
    suspend fun deleteAllItineraryPlaces()

    @Query("DELETE FROM itineraries")
    suspend fun deleteAllItineraries()
}
