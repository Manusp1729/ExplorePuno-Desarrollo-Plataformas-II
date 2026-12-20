package co.bitfuse.roamready.domain.usecase.city

import co.bitfuse.roamready.domain.repository.CityRepository
import javax.inject.Inject

class RefreshCitiesUseCase @Inject constructor(
    private val repository: CityRepository,
) {
    suspend operator fun invoke(): Result<Unit> = repository.refreshCities()
}
