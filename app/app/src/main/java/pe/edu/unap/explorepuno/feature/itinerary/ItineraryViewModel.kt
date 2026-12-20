package pe.edu.unap.explorepuno.feature.itinerary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import pe.edu.unap.explorepuno.domain.model.City
import pe.edu.unap.explorepuno.domain.model.Itinerary
import pe.edu.unap.explorepuno.domain.model.Place
import pe.edu.unap.explorepuno.domain.model.SyncState
import pe.edu.unap.explorepuno.domain.usecase.city.ObserveCitiesUseCase
import pe.edu.unap.explorepuno.domain.usecase.itinerary.AddPlaceToItineraryUseCase
import pe.edu.unap.explorepuno.domain.usecase.itinerary.CreateItineraryUseCase
import pe.edu.unap.explorepuno.domain.usecase.itinerary.MarkPlaceVisitedUseCase
import pe.edu.unap.explorepuno.domain.usecase.itinerary.ObserveItineraryUseCase
import pe.edu.unap.explorepuno.domain.usecase.itinerary.RemovePlaceFromItineraryUseCase
import pe.edu.unap.explorepuno.domain.usecase.saved.ObserveSavedPlacesUseCase
import pe.edu.unap.explorepuno.domain.usecase.sync.ObserveSyncStateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ItineraryViewModel @Inject constructor(
    observeItineraries: ObserveItineraryUseCase,
    observeSavedPlaces: ObserveSavedPlacesUseCase,
    observeCities: ObserveCitiesUseCase,
    observeSyncState: ObserveSyncStateUseCase,
    private val createItinerary: CreateItineraryUseCase,
    private val addPlace: AddPlaceToItineraryUseCase,
    private val removePlace: RemovePlaceFromItineraryUseCase,
    private val markVisited: MarkPlaceVisitedUseCase,
) : ViewModel() {
    private val tripTitle = MutableStateFlow("")
    private val selectedCityId = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val content = combine(
        observeItineraries(),
        observeSavedPlaces(),
        observeCities(),
        observeSyncState(),
    ) { itineraries, saved, cities, sync -> Content(itineraries, saved, cities, sync) }

    private val controls = combine(
        tripTitle,
        selectedCityId,
        errorMessage,
    ) { title, cityId, error -> Controls(title, cityId, error) }

    val uiState: StateFlow<ItineraryUiState> = combine(content, controls) { data, control ->
        val cityNames = data.cities.associate { it.id to it.name }
        val cityOptions = data.savedPlaces
            .map(Place::cityId)
            .distinct()
            .map { cityId -> ItineraryCityOptionUiModel(cityId, cityNames[cityId] ?: cityId.toDisplayName()) }
            .sortedBy(ItineraryCityOptionUiModel::cityName)
        ItineraryUiState(
            isLoading = false,
            isOnline = data.sync.isOnline,
            tripTitle = control.title,
            selectedCityId = control.cityId,
            cityOptions = cityOptions,
            itineraries = data.itineraries.map { itinerary ->
                val itineraryPlaceIds = itinerary.places.map { it.place.id }.toSet()
                ItineraryUiModel(
                    id = itinerary.id,
                    title = itinerary.title,
                    cityName = cityNames[itinerary.cityId] ?: itinerary.cityId.toDisplayName(),
                    places = itinerary.places.map { item ->
                        ItineraryPlaceUiModel(
                            id = item.place.id,
                            name = item.place.name,
                            categoryText = item.place.category.name.lowercase().replaceFirstChar(Char::uppercase),
                            isVisited = item.isVisited,
                        )
                    },
                    availablePlaces = data.savedPlaces
                        .filter { it.cityId == itinerary.cityId && it.id !in itineraryPlaceIds }
                        .map { ItineraryPlaceOptionUiModel(it.id, it.name) },
                    visitedCount = itinerary.places.count { it.isVisited },
                )
            },
            errorMessage = control.error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ItineraryUiState(),
    )

    fun onTitleChanged(value: String) {
        tripTitle.value = value
    }

    fun onCitySelected(cityId: String) {
        selectedCityId.value = cityId
    }

    fun create() {
        val cityId = selectedCityId.value
        if (tripTitle.value.isBlank() || cityId == null) {
            errorMessage.value = "Enter a trip title and choose a city with saved places."
            return
        }
        mutate {
            createItinerary(tripTitle.value, cityId)
            tripTitle.value = ""
        }
    }

    fun addPlace(itineraryId: String, placeId: String) = mutate {
        addPlace.invoke(itineraryId, placeId)
    }

    fun removePlace(itineraryId: String, placeId: String) = mutate {
        removePlace.invoke(itineraryId, placeId)
    }

    fun markVisited(itineraryId: String, placeId: String, isVisited: Boolean) = mutate {
        markVisited.invoke(itineraryId, placeId, isVisited)
    }

    fun dismissError() {
        errorMessage.value = null
    }

    private fun mutate(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                errorMessage.value = null
                block()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                errorMessage.value = throwable.message ?: "Unable to update itinerary."
            }
        }
    }

    private fun String.toDisplayName(): String =
        split('-').joinToString(" ") { it.replaceFirstChar(Char::uppercase) }

    private data class Content(
        val itineraries: List<Itinerary>,
        val savedPlaces: List<Place>,
        val cities: List<City>,
        val sync: SyncState,
    )

    private data class Controls(val title: String, val cityId: String?, val error: String?)
}
