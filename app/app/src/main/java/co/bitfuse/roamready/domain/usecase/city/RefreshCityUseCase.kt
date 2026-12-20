package co.bitfuse.roamready.domain.usecase.city

import co.bitfuse.roamready.domain.repository.CityRepository
import javax.inject.Inject

class RefreshCityUseCase @Inject constructor(
    private val repository: CityRepository,
) {
    suspend operator fun invoke(cityId: String): Result<Unit> = repository.refreshCity(cityId)
}
