package co.bitfuse.roamready.domain.repository

import co.bitfuse.roamready.domain.model.Place
import kotlinx.coroutines.flow.Flow

interface PlaceRepository {
    fun observePlaces(cityId: String): Flow<List<Place>>
    fun observePlace(placeId: String): Flow<Place?>
    suspend fun refreshPlaces(cityId: String): Result<Unit>
}
