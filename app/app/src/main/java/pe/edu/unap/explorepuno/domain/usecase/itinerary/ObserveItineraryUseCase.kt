package pe.edu.unap.explorepuno.domain.usecase.itinerary

import pe.edu.unap.explorepuno.domain.model.Itinerary
import pe.edu.unap.explorepuno.domain.repository.ItineraryRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveItineraryUseCase @Inject constructor(
    private val repository: ItineraryRepository,
) {
    operator fun invoke(): Flow<List<Itinerary>> = repository.observeItineraries()
}
