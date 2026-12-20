package pe.edu.unap.explorepuno.domain.usecase.saved

import pe.edu.unap.explorepuno.domain.repository.SavedPlaceRepository
import javax.inject.Inject

class RemoveSavedPlaceUseCase @Inject constructor(
    private val repository: SavedPlaceRepository,
) {
    suspend operator fun invoke(placeId: String) = repository.unsavePlace(placeId)
}
