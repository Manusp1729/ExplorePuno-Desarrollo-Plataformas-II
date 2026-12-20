package co.bitfuse.roamready.domain.repository

import co.bitfuse.roamready.domain.model.Place
import kotlinx.coroutines.flow.Flow

interface SavedPlaceRepository {
    fun observeSavedPlaces(): Flow<List<Place>>
    suspend fun savePlace(placeId: String)
    suspend fun unsavePlace(placeId: String)
}
