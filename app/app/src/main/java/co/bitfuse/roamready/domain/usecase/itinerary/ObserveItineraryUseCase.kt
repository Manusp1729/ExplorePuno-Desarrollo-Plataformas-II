package co.bitfuse.roamready.domain.usecase.itinerary

import co.bitfuse.roamready.domain.model.Itinerary
import co.bitfuse.roamready.domain.repository.ItineraryRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveItineraryUseCase @Inject constructor(
    private val repository: ItineraryRepository,
) {
    operator fun invoke(): Flow<List<Itinerary>> = repository.observeItineraries()
}
