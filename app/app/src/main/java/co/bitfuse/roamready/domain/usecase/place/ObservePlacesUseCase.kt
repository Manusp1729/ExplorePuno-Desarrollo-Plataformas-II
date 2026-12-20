package co.bitfuse.roamready.domain.usecase.place

import co.bitfuse.roamready.domain.model.Place
import co.bitfuse.roamready.domain.repository.PlaceRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObservePlacesUseCase @Inject constructor(
    private val repository: PlaceRepository,
) {
    operator fun invoke(cityId: String): Flow<List<Place>> = repository.observePlaces(cityId)
}
