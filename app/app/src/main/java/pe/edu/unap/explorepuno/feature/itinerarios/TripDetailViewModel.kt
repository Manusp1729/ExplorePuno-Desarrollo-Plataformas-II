package pe.edu.unap.explorepuno.feature.itinerarios

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.edu.unap.explorepuno.core.common.time.Clock
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.Trip
import pe.edu.unap.explorepuno.domain.repository.TripRepository

data class TripDetailUiState(
    val trip: UiState<Trip> = UiState.Loading,
    /** Hay un cambio en camino: se desactivan los botones para no enviar dos a la vez. */
    val isBusy: Boolean = false,
    /** Error de la última acción; lo ya cargado se sigue mostrando. */
    val actionError: String? = null,
    val form: TripForm? = null,
    val confirmDelete: Boolean = false,
    val deleted: Boolean = false,
)

/** Detalle de un itinerario: reordenar, marcar visitado, quitar, editar y eliminar (RF-07, RF-08, CA-04). */
@HiltViewModel
class TripDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val trips: TripRepository,
    private val clock: Clock,
) : ViewModel() {
    private val tripId: Int? = savedStateHandle.get<Int>(TRIP_ID_ARG)

    private val _uiState = MutableStateFlow(TripDetailUiState())
    val uiState: StateFlow<TripDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    /** Hoy según el reloj inyectado: para «En 5 días» y para validar la fecha. */
    fun today(): java.time.LocalDate =
        java.time.Instant.ofEpochMilli(clock.currentTimeMillis()).atZone(java.time.ZoneId.systemDefault()).toLocalDate()

    private val current: Trip? get() = (_uiState.value.trip as? UiState.Success)?.data

    fun load() {
        val id = tripId ?: run {
            _uiState.update { it.copy(trip = UiState.Error("Este itinerario no existe.")) }
            return
        }
        _uiState.update { it.copy(trip = UiState.Loading, actionError = null) }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    trip = trips.get(id).fold(
                        onSuccess = { trip -> UiState.Success(trip) },
                        onFailure = { error -> UiState.Error(error.message ?: "No se pudo abrir el itinerario.") },
                    ),
                )
            }
        }
    }

    /** Sube o baja una parada una posición y guarda el orden completo en el servidor. */
    fun move(stopId: Int, offset: Int) {
        val trip = current ?: return
        val ids = trip.stops.map { it.id }.toMutableList()
        val from = ids.indexOf(stopId)
        val to = from + offset
        if (from < 0 || to !in ids.indices) return
        ids.add(to, ids.removeAt(from))
        perform { trips.reorder(trip.id, ids) }
    }

    fun setVisited(stopId: Int, visited: Boolean) {
        val trip = current ?: return
        perform { trips.setVisited(trip.id, stopId, visited) }
    }

    fun remove(stopId: Int) {
        val trip = current ?: return
        perform { trips.removeStop(trip.id, stopId) }
    }

    fun dismissError() = _uiState.update { it.copy(actionError = null) }

    fun openEdit() {
        val trip = current ?: return
        _uiState.update { it.copy(form = TripForm(name = trip.name, date = trip.date, notes = trip.notes.orEmpty())) }
    }

    fun dismissForm() = _uiState.update { it.copy(form = null) }
    fun onNameChange(value: String) = _uiState.update { s -> s.copy(form = s.form?.copy(name = value, nameError = null, error = null)) }
    fun onDateChange(value: java.time.LocalDate) =
        _uiState.update { s -> s.copy(form = s.form?.copy(date = value, dateError = null, error = null)) }
    fun onNotesChange(value: String) = _uiState.update { s -> s.copy(form = s.form?.copy(notes = value, notesError = null, error = null)) }

    fun saveEdit() {
        val trip = current ?: return
        val form = _uiState.value.form?.validated(today()) ?: return
        if (!form.isValid || form.isSending) {
            _uiState.update { it.copy(form = form) }
            return
        }
        _uiState.update { it.copy(form = form.copy(isSending = true)) }
        viewModelScope.launch {
            trips.update(trip.id, form.name, form.date, form.notes).fold(
                onSuccess = { updated -> _uiState.update { it.copy(trip = UiState.Success(updated), form = null) } },
                onFailure = { error -> _uiState.update { s -> s.copy(form = s.form?.withServerError(error)) } },
            )
        }
    }

    fun askDelete() = _uiState.update { it.copy(confirmDelete = true) }
    fun dismissDelete() = _uiState.update { it.copy(confirmDelete = false) }

    fun delete() {
        val trip = current ?: return
        _uiState.update { it.copy(confirmDelete = false, isBusy = true) }
        viewModelScope.launch {
            trips.delete(trip.id).fold(
                onSuccess = { _uiState.update { it.copy(isBusy = false, deleted = true) } },
                onFailure = { error -> _uiState.update { it.copy(isBusy = false, actionError = error.message) } },
            )
        }
    }

    private fun perform(action: suspend () -> Result<Trip>) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, actionError = null) }
        viewModelScope.launch {
            action().fold(
                onSuccess = { updated -> _uiState.update { it.copy(trip = UiState.Success(updated), isBusy = false) } },
                // Si falla (por ejemplo, sin red), se queda lo que se veía y se explica el error.
                onFailure = { error ->
                    _uiState.update { it.copy(isBusy = false, actionError = error.message ?: "No se pudo guardar el cambio.") }
                },
            )
        }
    }

    companion object {
        /** Igual que la propiedad de la ruta `DetalleItinerario(itinerarioId)` en Rutas.kt. */
        const val TRIP_ID_ARG = "itinerarioId"
    }
}
