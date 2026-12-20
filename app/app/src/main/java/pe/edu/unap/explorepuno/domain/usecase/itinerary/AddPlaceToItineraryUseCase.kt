package pe.edu.unap.explorepuno.domain.usecase.itinerary

import pe.edu.unap.explorepuno.domain.repository.ItineraryRepository
import javax.inject.Inject

class AddPlaceToItineraryUseCase @Inject constructor(
    private val repository: ItineraryRepository,
) {
    suspend operator fun invoke(itineraryId: String, placeId: String) =
        repository.addPlace(itineraryId, placeId)
}
