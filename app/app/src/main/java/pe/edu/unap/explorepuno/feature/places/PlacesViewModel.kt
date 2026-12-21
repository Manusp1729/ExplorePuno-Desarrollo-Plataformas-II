package pe.edu.unap.explorepuno.feature.places

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import pe.edu.unap.explorepuno.core.common.time.RelativeTimeFormatter
import pe.edu.unap.explorepuno.domain.model.City
import pe.edu.unap.explorepuno.domain.model.Place
import pe.edu.unap.explorepuno.domain.model.PlaceCategory
import pe.edu.unap.explorepuno.domain.model.SyncState
import pe.edu.unap.explorepuno.domain.usecase.city.ObserveCityDetailUseCase
import pe.edu.unap.explorepuno.domain.usecase.place.FilterPlacesUseCase
import pe.edu.unap.explorepuno.domain.usecase.place.ObservePlacesUseCase
import pe.edu.unap.explorepuno.domain.usecase.place.RefreshPlacesUseCase
import pe.edu.unap.explorepuno.domain.usecase.place.SavePlaceUseCase
import pe.edu.unap.explorepuno.domain.usecase.place.SearchPlacesUseCase
import pe.edu.unap.explorepuno.domain.usecase.place.UnsavePlaceUseCase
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
class PlacesViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observePlaces: ObservePlacesUseCase,
    observeCity: ObserveCityDetailUseCase,
    observeSyncState: ObserveSyncStateUseCase,
    private val refreshPlaces: RefreshPlacesUseCase,
    private val savePlace: SavePlaceUseCase,
    private val unsavePlace: UnsavePlaceUseCase,
    private val searchPlaces: SearchPlacesUseCase,
    private val filterPlaces: FilterPlacesUseCase,
    private val timeFormatter: RelativeTimeFormatter,
) : ViewModel() {
    private val cityId: String = checkNotNull(savedStateHandle["cityId"])
    private val query = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow<PlaceCategory?>(null)
    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val content = combine(
        observePlaces(cityId),
        observeCity(cityId),
        observeSyncState(),
    ) { places, city, sync -> Content(places, city, sync) }

    private val controls = combine(
        query,
        selectedCategory,
        isRefreshing,
        errorMessage,
    ) { search, category, refreshing, error -> Controls(search, category, refreshing, error) }

    val uiState: StateFlow<PlacesUiState> = combine(content, controls) { data, control ->
        val searched = searchPlaces(data.places, control.query)
        val filtered = filterPlaces(searched, control.category)
        PlacesUiState(
            isLoading = false,
            isRefreshing = control.isRefreshing,
            cityName = data.city?.name ?: "Places",
            query = control.query,
            selectedCategory = control.category,
            places = filtered.map(Place::toUiModel),
            isOnline = data.sync.isOnline,
            cacheStatus = data.sync.cacheStatus,
            lastSyncText = data.sync.lastSuccessfulSync?.let(timeFormatter::format),
            errorMessage = control.error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlacesUiState(),
    )

    fun onSearchQueryChanged(value: String) {
        query.value = value
    }

    fun onCategorySelected(category: PlaceCategory?) {
        selectedCategory.value = category
    }

    fun refresh() {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            errorMessage.value = null
            refreshPlaces(cityId).onFailure {
                errorMessage.value = it.message ?: "No se pudieron actualizar los lugares."
            }
            isRefreshing.value = false
        }
    }

    fun onSaveToggled(place: PlaceUiModel) {
        viewModelScope.launch {
            try {
                if (place.isSaved) unsavePlace(place.id) else savePlace(place.id)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                errorMessage.value = throwable.message ?: "No se pudieron actualizar tus lugares guardados."
            }
        }
    }

    fun dismissError() {
        errorMessage.value = null
    }

    private data class Content(val places: List<Place>, val city: City?, val sync: SyncState)
    private data class Controls(
        val query: String,
        val category: PlaceCategory?,
        val isRefreshing: Boolean,
        val error: String?,
    )
}
