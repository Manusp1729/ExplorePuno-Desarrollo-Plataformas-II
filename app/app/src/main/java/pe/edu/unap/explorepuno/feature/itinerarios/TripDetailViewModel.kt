package pe.edu.unap.explorepuno.feature.itinerarios

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.edu.unap.explorepuno.core.common.time.Clock
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.Trip
import pe.edu.unap.explorepuno.domain.model.TripStop
import pe.edu.unap.explorepuno.domain.repository.TripRepository

/** Editor de la nota de una parada. */
data class StopNoteForm(
    val stopId: Int,
    val placeName: String,
    val text: String,
    val error: String? = null,
    val isSending: Boolean = false,
) {
    companion object {
        const val MAX_LENGTH = 300
    }
}

/** Parada recién quitada, con lo necesario para devolverla a su sitio. */
data class RemovedStop(val stop: TripStop, val index: Int)

data class TripDetailUiState(
    val trip: UiState<Trip> = UiState.Loading,
    /** Hay un cambio en camino: se desactivan los botones para no enviar dos a la vez. */
    val isBusy: Boolean = false,
    /** Error de la última acción; lo ya cargado se sigue mostrando. */
    val actionError: String? = null,
    val form: TripForm? = null,
    val noteForm: StopNoteForm? = null,
    val removed: RemovedStop? = null,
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

    /** Al volver a la pantalla (por ejemplo, tras agregar lugares desde el mapa) se trae lo nuevo sin parpadeos. */
    fun refresh() {
        val shown = current ?: return
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            trips.get(shown.id).onSuccess { fresh ->
                // Si mientras tanto hubo un cambio, vale ese y no esta respuesta más antigua.
                _uiState.update { if (current === shown && !it.isBusy) it.copy(trip = UiState.Success(fresh)) else it }
            }
        }
    }

    fun today(): LocalDate = Instant.ofEpochMilli(clock.currentTimeMillis()).atZone(ZoneId.systemDefault()).toLocalDate()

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

    /** Quita la parada enseguida y guarda sus datos por si la persona toca "Deshacer". */
    fun remove(stopId: Int) {
        val trip = current ?: return
        val index = trip.stops.indexOfFirst { it.id == stopId }
        if (index < 0) return
        val removed = RemovedStop(trip.stops[index], index)
        perform(onDone = { it.copy(removed = removed) }) { trips.removeStop(trip.id, stopId) }
    }

    fun forgetRemoved() = _uiState.update { it.copy(removed = null) }

    /** Vuelve a agregar el lugar con su nota, en la misma posición y con su marca de visitado. */
    fun undoRemove() {
        val trip = current ?: return
        val (stop, index) = _uiState.value.removed ?: return
        perform(onDone = { it.copy(removed = null) }) {
            runCatching {
                var restored = trips.addStop(trip.id, stop.place.id, stop.note).getOrThrow()
                try {
                    val newId = restored.stops.first { it.place.id == stop.place.id }.id
                    val ids = restored.stops.map { it.id }.filter { it != newId }.toMutableList()
                    if (index < ids.size) {
                        ids.add(index, newId)
                        restored = trips.reorder(trip.id, ids).getOrThrow()
                    }
                    if (stop.visited) restored = trips.setVisited(trip.id, newId, true).getOrThrow()
                } catch (error: ApiException) {
                    // El lugar ya volvió, aunque no a su sitio exacto: se muestra lo que hay en el servidor.
                    _uiState.update { it.copy(trip = UiState.Success(restored)) }
                    throw error
                }
                restored
            }
        }
    }

    fun openNote(stopId: Int) {
        val stop = current?.stops?.firstOrNull { it.id == stopId } ?: return
        _uiState.update { it.copy(noteForm = StopNoteForm(stop.id, stop.place.name, stop.note.orEmpty())) }
    }

    fun onNoteChange(value: String) = _uiState.update { s -> s.copy(noteForm = s.noteForm?.copy(text = value, error = null)) }
    fun dismissNote() = _uiState.update { it.copy(noteForm = null) }

    fun saveNote() {
        val trip = current ?: return
        val form = _uiState.value.noteForm ?: return
        if (form.isSending) return
        if (form.text.trim().length > StopNoteForm.MAX_LENGTH) {
            _uiState.update { it.copy(noteForm = form.copy(error = "La nota no puede pasar de ${StopNoteForm.MAX_LENGTH} caracteres")) }
            return
        }
        _uiState.update { it.copy(noteForm = form.copy(isSending = true, error = null)) }
        viewModelScope.launch {
            trips.setNote(trip.id, form.stopId, form.text).fold(
                onSuccess = { updated -> _uiState.update { it.copy(trip = UiState.Success(updated), noteForm = null) } },
                onFailure = { error ->
                    _uiState.update { s ->
                        s.copy(noteForm = s.noteForm?.copy(isSending = false, error = error.message ?: "No se pudo guardar la nota."))
                    }
                },
            )
        }
    }

    fun dismissError() = _uiState.update { it.copy(actionError = null) }

    fun openEdit() {
        val trip = current ?: return
        _uiState.update { it.copy(form = TripForm(name = trip.name, date = trip.date, notes = trip.notes.orEmpty())) }
    }

    fun dismissForm() = _uiState.update { it.copy(form = null) }
    fun onNameChange(value: String) = _uiState.update { s -> s.copy(form = s.form?.copy(name = value, nameError = null, error = null)) }
    fun onDateChange(value: LocalDate) =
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

    private fun perform(onDone: (TripDetailUiState) -> TripDetailUiState = { it }, action: suspend () -> Result<Trip>) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, actionError = null, removed = null) }
        viewModelScope.launch {
            action().fold(
                onSuccess = { updated -> _uiState.update { onDone(it.copy(trip = UiState.Success(updated), isBusy = false)) } },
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
