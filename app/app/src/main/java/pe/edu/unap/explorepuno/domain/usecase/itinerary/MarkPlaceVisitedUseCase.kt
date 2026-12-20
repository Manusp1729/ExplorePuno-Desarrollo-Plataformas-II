package pe.edu.unap.explorepuno.domain.usecase.itinerary

import pe.edu.unap.explorepuno.domain.repository.ItineraryRepository
import javax.inject.Inject

class MarkPlaceVisitedUseCase @Inject constructor(
    private val repository: ItineraryRepository,
) {
    suspend operator fun invoke(itineraryId: String, placeId: String, isVisited: Boolean) =
        repository.markVisited(itineraryId, placeId, isVisited)
}
