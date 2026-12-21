package pe.edu.unap.explorepuno.feature.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import pe.edu.unap.explorepuno.domain.usecase.city.ObserveCitiesUseCase
import pe.edu.unap.explorepuno.domain.usecase.saved.ObserveSavedPlacesUseCase
import pe.edu.unap.explorepuno.domain.usecase.saved.RemoveSavedPlaceUseCase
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
class SavedViewModel @Inject constructor(
    observeSavedPlaces: ObserveSavedPlacesUseCase,
    observeCities: ObserveCitiesUseCase,
    observeSyncState: ObserveSyncStateUseCase,
    private val removeSavedPlace: RemoveSavedPlaceUseCase,
) : ViewModel() {
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SavedUiState> = combine(
        observeSavedPlaces(),
        observeCities(),
        observeSyncState(),
        errorMessage,
    ) { savedPlaces, cities, sync, error ->
        val cityNames = cities.associate { it.id to it.name }
        val groups = savedPlaces
            .groupBy { it.cityId }
            .map { (cityId, places) ->
                SavedCityGroupUiModel(
                    cityId = cityId,
                    cityName = cityNames[cityId] ?: cityId.toDisplayName(),
                    places = places.map { it.toSavedUiModel() },
                )
            }
            .sortedBy(SavedCityGroupUiModel::cityName)
        SavedUiState(
            isLoading = false,
            groups = groups,
            isOnline = sync.isOnline,
            errorMessage = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavedUiState(),
    )

    fun remove(placeId: String) {
        viewModelScope.launch {
            try {
                removeSavedPlace(placeId)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                errorMessage.value = throwable.message ?: "No se pudo quitar el lugar guardado."
            }
        }
    }

    fun dismissError() {
        errorMessage.value = null
    }

    private fun String.toDisplayName(): String =
        split('-').joinToString(" ") { word -> word.replaceFirstChar(Char::uppercase) }
}
