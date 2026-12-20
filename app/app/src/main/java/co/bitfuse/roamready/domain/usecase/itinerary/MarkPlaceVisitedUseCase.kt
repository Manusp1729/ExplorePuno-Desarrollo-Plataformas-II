package co.bitfuse.roamready.domain.usecase.itinerary

import co.bitfuse.roamready.domain.repository.ItineraryRepository
import javax.inject.Inject

class MarkPlaceVisitedUseCase @Inject constructor(
    private val repository: ItineraryRepository,
) {
    suspend operator fun invoke(itineraryId: String, placeId: String, isVisited: Boolean) =
        repository.markVisited(itineraryId, placeId, isVisited)
}
