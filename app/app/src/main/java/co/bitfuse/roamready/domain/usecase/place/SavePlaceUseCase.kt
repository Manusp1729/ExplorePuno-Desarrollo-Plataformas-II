package co.bitfuse.roamready.domain.usecase.place

import co.bitfuse.roamready.domain.repository.SavedPlaceRepository
import javax.inject.Inject

class SavePlaceUseCase @Inject constructor(
    private val repository: SavedPlaceRepository,
) {
    suspend operator fun invoke(placeId: String) = repository.savePlace(placeId)
}
