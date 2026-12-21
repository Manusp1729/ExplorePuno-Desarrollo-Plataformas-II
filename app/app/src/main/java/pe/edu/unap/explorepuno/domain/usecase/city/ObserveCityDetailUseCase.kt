package pe.edu.unap.explorepuno.domain.usecase.city

import pe.edu.unap.explorepuno.domain.model.City
import pe.edu.unap.explorepuno.domain.repository.CityRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveCityDetailUseCase @Inject constructor(
    private val repository: CityRepository,
) {
    operator fun invoke(cityId: String): Flow<City?> = repository.observeCity(cityId)
}
