package pe.edu.unap.explorepuno.domain.repository

import pe.edu.unap.explorepuno.domain.model.Place
import kotlinx.coroutines.flow.Flow

interface SavedPlaceRepository {
    fun observeSavedPlaces(): Flow<List<Place>>
    suspend fun savePlace(placeId: String)
    suspend fun unsavePlace(placeId: String)
}
