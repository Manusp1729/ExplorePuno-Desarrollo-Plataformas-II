package pe.edu.unap.explorepuno.domain.usecase.place

import pe.edu.unap.explorepuno.domain.model.Place
import pe.edu.unap.explorepuno.domain.repository.PlaceRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObservePlacesUseCase @Inject constructor(
    private val repository: PlaceRepository,
) {
    operator fun invoke(cityId: String): Flow<List<Place>> = repository.observePlaces(cityId)
}
