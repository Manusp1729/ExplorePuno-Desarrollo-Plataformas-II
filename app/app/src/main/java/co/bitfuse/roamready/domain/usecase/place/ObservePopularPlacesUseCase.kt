package co.bitfuse.roamready.domain.usecase.place

import co.bitfuse.roamready.domain.model.Place
import co.bitfuse.roamready.domain.repository.PlaceRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ObservePopularPlacesUseCase @Inject constructor(
    private val repository: PlaceRepository,
) {
    operator fun invoke(cityId: String, limit: Int = 3): Flow<List<Place>> =
        repository.observePlaces(cityId).map { places -> places.take(limit) }
}
