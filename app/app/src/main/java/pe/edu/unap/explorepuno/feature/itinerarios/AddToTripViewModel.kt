package pe.edu.unap.explorepuno.feature.itinerarios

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
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.model.Trip
import pe.edu.unap.explorepuno.domain.repository.AuthRepository
import pe.edu.unap.explorepuno.domain.repository.TripRepository

data class AddToTripUiState(
    val isOpen: Boolean = false,
    /** Sin sesión, la hoja invita a entrar en lugar de mostrar itinerarios. */
    val needsLogin: Boolean = false,
    val trips: UiState<List<Trip>> = UiState.Loading,
    val sendingTripId: Int? = null,
    /** Formulario de "Crear uno nuevo" dentro de la misma hoja; null si se está eligiendo. */
    val form: TripForm? = null,
    val error: String? = null,
    val message: String? = null,
)

/** "Agregar a itinerario" desde la ficha de un lugar o desde el mapa (I3, RF-08, boceto P-10). */
@HiltViewModel
class AddToTripViewModel @Inject constructor(
    private val trips: TripRepository,
    private val auth: AuthRepository,
    private val clock: Clock,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AddToTripUiState())
    val uiState: StateFlow<AddToTripUiState> = _uiState.asStateFlow()

    fun open() {
        val signedIn = auth.session.value is SessionState.SignedIn
        _uiState.value = AddToTripUiState(isOpen = true, needsLogin = !signedIn)
        if (signedIn) load()
    }

    fun load() {
        _uiState.update { it.copy(trips = UiState.Loading, error = null) }
        viewModelScope.launch {
            val result = trips.list().fold(
                onSuccess = { list ->
                    if (list.isEmpty()) {
                        UiState.Empty("Tu primer itinerario", "Ponle un nombre y una fecha, y este lugar será su primera parada.")
                    } else {
                        // Primero los próximos: son los que se están armando.
                        val agenda = agendaOf(list, today())
                        UiState.Success(agenda.upcoming.flatMap { it.trips } + agenda.past)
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
        viewModelScope.launch { send(trip, placeId) }
    }

    private suspend fun send(trip: Trip, placeId: Int) {
        trips.addStop(trip.id, placeId).fold(
            onSuccess = { _uiState.update { AddToTripUiState(message = "Agregado a «${trip.name}».") } },
            onFailure = { error ->
                _uiState.update { it.copy(sendingTripId = null, error = error.message ?: "No se pudo agregar.") }
            },
        )
    }

    fun openCreate() = _uiState.update { it.copy(form = TripForm(date = today()), error = null) }
    fun dismissCreate() = _uiState.update { it.copy(form = null) }
    fun onNameChange(value: String) = _uiState.update { s -> s.copy(form = s.form?.copy(name = value, nameError = null, error = null)) }
    fun onDateChange(value: LocalDate) = _uiState.update { s -> s.copy(form = s.form?.copy(date = value, dateError = null, error = null)) }
    fun onNotesChange(value: String) = _uiState.update { s -> s.copy(form = s.form?.copy(notes = value, notesError = null, error = null)) }

    /** Crea el itinerario y agrega el lugar. Si falla lo segundo, el itinerario ya creado queda en la lista. */
    fun createAndAdd(placeId: Int) {
        val form = _uiState.value.form?.validated(today()) ?: return
        if (!form.isValid || form.isSending) {
            _uiState.update { it.copy(form = form) }
            return
        }
        _uiState.update { it.copy(form = form.copy(isSending = true, error = null)) }
        viewModelScope.launch {
            trips.create(form.name, form.date, form.notes).fold(
                onSuccess = { trip ->
                    _uiState.update { s ->
                        val known = (s.trips as? UiState.Success)?.data.orEmpty()
                        s.copy(form = null, trips = UiState.Success(listOf(trip) + known), sendingTripId = trip.id)
                    }
                    send(trip, placeId)
                },
                onFailure = { error -> _uiState.update { s -> s.copy(form = s.form?.withServerError(error)) } },
            )
        }
    }

    private fun today(): LocalDate = Instant.ofEpochMilli(clock.currentTimeMillis()).atZone(ZoneId.systemDefault()).toLocalDate()
}
