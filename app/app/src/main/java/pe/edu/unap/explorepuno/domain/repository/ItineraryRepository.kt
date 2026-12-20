package pe.edu.unap.explorepuno.domain.repository

import pe.edu.unap.explorepuno.domain.model.Itinerary
import kotlinx.coroutines.flow.Flow

interface ItineraryRepository {
    fun observeItineraries(): Flow<List<Itinerary>>
    fun observeItinerary(itineraryId: String): Flow<Itinerary?>
    suspend fun createItinerary(id: String, title: String, cityId: String)
    suspend fun addPlace(itineraryId: String, placeId: String)
    suspend fun removePlace(itineraryId: String, placeId: String)
    suspend fun markVisited(itineraryId: String, placeId: String, isVisited: Boolean)
}
