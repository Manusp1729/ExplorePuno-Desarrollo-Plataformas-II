package pe.edu.unap.explorepuno.feature.itinerarios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.Trip
import pe.edu.unap.explorepuno.domain.repository.TripRepository

data class AddToTripUiState(
    val isOpen: Boolean = false,
    val trips: UiState<List<Trip>> = UiState.Loading,
    val sendingTripId: Int? = null,
    val error: String? = null,
    val message: String? = null,
)

/** "Agregar a itinerario" desde la ficha de un lugar (I3, RF-08). */
@HiltViewModel
class AddToTripViewModel @Inject constructor(
    private val trips: TripRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AddToTripUiState())
    val uiState: StateFlow<AddToTripUiState> = _uiState.asStateFlow()

    fun open() {
        _uiState.update { it.copy(isOpen = true, trips = UiState.Loading, error = null, message = null) }
        viewModelScope.launch {
            val result = trips.list().fold(
                onSuccess = { list ->
                    if (list.isEmpty()) {
                        UiState.Empty("No tienes itinerarios", "Crea uno en la pestaña Itinerarios y vuelve a esta ficha.")
                    } else {
                        UiState.Success(list.sortedBy { it.date })
                    }
                },
                onFailure = { UiState.Error(it.message ?: "No se pudieron cargar tus itinerarios.") },
            )
            _uiState.update { it.copy(trips = result) }
        }
    }

    fun dismiss() = _uiState.update { AddToTripUiState() }

    fun clearMessage() = _uiState.update { it.copy(message = null) }

    fun add(trip: Trip, placeId: Int) {
        if (_uiState.value.sendingTripId != null) return
        _uiState.update { it.copy(sendingTripId = trip.id, error = null) }
        viewModelScope.launch {
            trips.addStop(trip.id, placeId).fold(
                onSuccess = {
                    _uiState.update { AddToTripUiState(message = "Agregado a «${trip.name}».") }
                },
                onFailure = { error ->
                    _uiState.update { it.copy(sendingTripId = null, error = error.message ?: "No se pudo agregar.") }
                },
            )
        }
    }
}
