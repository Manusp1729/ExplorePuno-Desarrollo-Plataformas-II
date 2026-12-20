package co.bitfuse.roamready.domain.usecase.saved

import co.bitfuse.roamready.domain.repository.SavedPlaceRepository
import javax.inject.Inject

class RemoveSavedPlaceUseCase @Inject constructor(
    private val repository: SavedPlaceRepository,
) {
    suspend operator fun invoke(placeId: String) = repository.unsavePlace(placeId)
}
