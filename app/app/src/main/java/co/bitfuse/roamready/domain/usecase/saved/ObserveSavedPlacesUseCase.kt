package co.bitfuse.roamready.domain.usecase.saved

import co.bitfuse.roamready.domain.model.Place
import co.bitfuse.roamready.domain.repository.SavedPlaceRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveSavedPlacesUseCase @Inject constructor(
    private val repository: SavedPlaceRepository,
) {
    operator fun invoke(): Flow<List<Place>> = repository.observeSavedPlaces()
}
