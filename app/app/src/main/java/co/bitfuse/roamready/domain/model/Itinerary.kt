package co.bitfuse.roamready.domain.model

data class Itinerary(
    val id: String,
    val title: String,
    val cityId: String,
    val places: List<ItineraryPlace>,
)

data class ItineraryPlace(
    val place: Place,
    val position: Int,
    val isVisited: Boolean,
)
