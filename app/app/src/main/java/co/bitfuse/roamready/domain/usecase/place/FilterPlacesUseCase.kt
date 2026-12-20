package co.bitfuse.roamready.domain.usecase.place

import co.bitfuse.roamready.domain.model.Place
import co.bitfuse.roamready.domain.model.PlaceCategory
import javax.inject.Inject

class FilterPlacesUseCase @Inject constructor() {
    operator fun invoke(places: List<Place>, category: PlaceCategory?): List<Place> =
        if (category == null) places else places.filter { it.category == category }
}
