package pe.edu.unap.explorepuno.domain.usecase.place

import pe.edu.unap.explorepuno.domain.model.Place
import pe.edu.unap.explorepuno.domain.model.PlaceCategory
import javax.inject.Inject

class FilterPlacesUseCase @Inject constructor() {
    operator fun invoke(places: List<Place>, category: PlaceCategory?): List<Place> =
        if (category == null) places else places.filter { it.category == category }
}
