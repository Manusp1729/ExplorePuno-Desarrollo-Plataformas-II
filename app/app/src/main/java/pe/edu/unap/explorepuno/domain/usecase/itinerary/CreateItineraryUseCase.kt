package pe.edu.unap.explorepuno.domain.usecase.itinerary

import pe.edu.unap.explorepuno.domain.repository.ItineraryRepository
import java.util.UUID
import javax.inject.Inject

class CreateItineraryUseCase @Inject constructor(
    private val repository: ItineraryRepository,
) {
    suspend operator fun invoke(title: String, cityId: String) {
        require(title.isNotBlank()) { "Trip title cannot be empty" }
        repository.createItinerary(
            id = "trip-${UUID.randomUUID()}",
            title = title.trim(),
            cityId = cityId,
        )
    }
}
