package co.bitfuse.roamready.domain.usecase.city

import co.bitfuse.roamready.domain.model.City
import co.bitfuse.roamready.domain.repository.CityRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveCitiesUseCase @Inject constructor(
    private val repository: CityRepository,
) {
    operator fun invoke(): Flow<List<City>> = repository.observeCities()
}
