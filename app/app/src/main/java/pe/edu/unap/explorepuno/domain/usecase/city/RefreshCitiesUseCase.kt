package pe.edu.unap.explorepuno.domain.usecase.city

import pe.edu.unap.explorepuno.domain.repository.CityRepository
import javax.inject.Inject

class RefreshCitiesUseCase @Inject constructor(
    private val repository: CityRepository,
) {
    suspend operator fun invoke(): Result<Unit> = repository.refreshCities()
}
