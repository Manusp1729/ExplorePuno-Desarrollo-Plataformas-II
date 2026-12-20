package pe.edu.unap.explorepuno.feature.itinerary

data class ItineraryUiState(
    val isLoading: Boolean = true,
    val isOnline: Boolean = true,
    val tripTitle: String = "",
    val selectedCityId: String? = null,
    val cityOptions: List<ItineraryCityOptionUiModel> = emptyList(),
    val itineraries: List<ItineraryUiModel> = emptyList(),
    val errorMessage: String? = null,
)

data class ItineraryCityOptionUiModel(
    val cityId: String,
    val cityName: String,
)

data class ItineraryUiModel(
    val id: String,
    val title: String,
    val cityName: String,
    val places: List<ItineraryPlaceUiModel>,
    val availablePlaces: List<ItineraryPlaceOptionUiModel>,
    val visitedCount: Int,
)

data class ItineraryPlaceUiModel(
    val id: String,
    val name: String,
    val categoryText: String,
    val isVisited: Boolean,
)

data class ItineraryPlaceOptionUiModel(
    val id: String,
    val name: String,
)
