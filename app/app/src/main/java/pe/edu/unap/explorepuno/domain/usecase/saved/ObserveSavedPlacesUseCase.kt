package pe.edu.unap.explorepuno.domain.usecase.saved

import pe.edu.unap.explorepuno.domain.model.Place
import pe.edu.unap.explorepuno.domain.repository.SavedPlaceRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveSavedPlacesUseCase @Inject constructor(
    private val repository: SavedPlaceRepository,
) {
    operator fun invoke(): Flow<List<Place>> = repository.observeSavedPlaces()
}
