package co.bitfuse.roamready.domain.usecase.itinerary

import co.bitfuse.roamready.domain.repository.ItineraryRepository
import javax.inject.Inject

class RemovePlaceFromItineraryUseCase @Inject constructor(
    private val repository: ItineraryRepository,
) {
    suspend operator fun invoke(itineraryId: String, placeId: String) =
        repository.removePlace(itineraryId, placeId)
}
