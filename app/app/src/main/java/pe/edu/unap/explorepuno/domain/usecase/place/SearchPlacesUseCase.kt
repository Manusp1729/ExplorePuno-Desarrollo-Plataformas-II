package pe.edu.unap.explorepuno.domain.usecase.place

import pe.edu.unap.explorepuno.domain.model.Place
import javax.inject.Inject

class SearchPlacesUseCase @Inject constructor() {
    operator fun invoke(places: List<Place>, query: String): List<Place> {
        val normalized = query.trim()
        if (normalized.isEmpty()) return places
        return places.filter { place ->
            place.name.contains(normalized, ignoreCase = true) ||
                place.description.contains(normalized, ignoreCase = true) ||
                place.category.name.contains(normalized, ignoreCase = true)
        }
    }
}
