package pe.edu.unap.explorepuno.domain.usecase.place

import pe.edu.unap.explorepuno.domain.repository.PlaceRepository
import javax.inject.Inject

class RefreshPlacesUseCase @Inject constructor(
    private val repository: PlaceRepository,
) {
    suspend operator fun invoke(cityId: String): Result<Unit> = repository.refreshPlaces(cityId)
}
