package pe.edu.unap.explorepuno.domain.usecase.place

import pe.edu.unap.explorepuno.domain.repository.SavedPlaceRepository
import javax.inject.Inject

class UnsavePlaceUseCase @Inject constructor(
    private val repository: SavedPlaceRepository,
) {
    suspend operator fun invoke(placeId: String) = repository.unsavePlace(placeId)
}
