package pe.edu.unap.explorepuno.feature.citydetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import pe.edu.unap.explorepuno.core.common.time.RelativeTimeFormatter
import pe.edu.unap.explorepuno.domain.usecase.city.ObserveCityDetailUseCase
import pe.edu.unap.explorepuno.domain.usecase.city.RefreshCityUseCase
import pe.edu.unap.explorepuno.domain.usecase.place.ObservePopularPlacesUseCase
import pe.edu.unap.explorepuno.domain.usecase.sync.ObserveSyncStateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class CityDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeCityDetail: ObserveCityDetailUseCase,
    observePopularPlaces: ObservePopularPlacesUseCase,
    observeSyncState: ObserveSyncStateUseCase,
    private val refreshCity: RefreshCityUseCase,
    private val timeFormatter: RelativeTimeFormatter,
) : ViewModel() {
    private val cityId: String = checkNotNull(savedStateHandle["cityId"])
    private val isRefreshing = MutableStateFlow(false)
    private val refreshError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<CityDetailUiState> = combine(
        observeCityDetail(cityId),
        observePopularPlaces(cityId),
        observeSyncState(),
        isRefreshing,
        refreshError,
    ) { city, places, syncState, refreshing, error ->
        CityDetailUiState(
            isLoading = false,
            isRefreshing = refreshing,
            city = city?.toDetailUiModel(timeFormatter.format(city.lastUpdated)),
            popularPlaces = places.map { it.toPreviewUiModel() },
            isOnline = syncState.isOnline,
            lastSyncText = syncState.lastSuccessfulSync?.let(timeFormatter::format),
            errorMessage = error ?: if (city == null) "La guía de esta ciudad todavía no está descargada." else null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CityDetailUiState(),
    )

    fun refresh() {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            refreshError.value = null
            refreshCity(cityId).onFailure {
                refreshError.value = it.message ?: "No se pudo actualizar esta ciudad."
            }
            isRefreshing.value = false
        }
    }

    fun dismissError() {
        refreshError.value = null
    }
}
