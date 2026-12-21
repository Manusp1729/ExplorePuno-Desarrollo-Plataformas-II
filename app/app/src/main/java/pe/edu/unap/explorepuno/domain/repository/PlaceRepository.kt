package pe.edu.unap.explorepuno.domain.repository

import pe.edu.unap.explorepuno.domain.model.Place
import kotlinx.coroutines.flow.Flow

interface PlaceRepository {
    fun observePlaces(cityId: String): Flow<List<Place>>
    fun observePlace(placeId: String): Flow<Place?>
    suspend fun refreshPlaces(cityId: String): Result<Unit>
}
