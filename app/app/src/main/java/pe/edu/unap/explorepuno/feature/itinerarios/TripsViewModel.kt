package pe.edu.unap.explorepuno.feature.itinerarios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.edu.unap.explorepuno.core.common.time.Clock
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.model.Trip
import pe.edu.unap.explorepuno.domain.repository.AuthRepository
import pe.edu.unap.explorepuno.domain.repository.TripRepository

/** Formulario de nombre, fecha y notas, compartido por "Nuevo itinerario" y "Editar". */
data class TripForm(
    val name: String = "",
    val date: LocalDate,
    val notes: String = "",
    val nameError: String? = null,
    val notesError: String? = null,
    val dateError: String? = null,
    val error: String? = null,
    val isSending: Boolean = false,
) {
    /** Valida en el cliente con las mismas reglas del servidor (RNF-09). */
    fun validated(today: LocalDate): TripForm = copy(
        nameError = when {
            name.trim().length < 3 -> "El nombre debe tener al menos 3 caracteres"
            name.trim().length > 100 -> "El nombre no puede pasar de 100 caracteres"
            else -> null
        },
        dateError = if (date.isBefore(today.minusYears(1))) "Elige una fecha reciente o futura" else null,
        notesError = if (notes.trim().length > NOTES_MAX) "Las notas no pueden pasar de $NOTES_MAX caracteres" else null,
    )

    val isValid: Boolean get() = nameError == null && dateError == null && notesError == null

    companion object {
        /** Igual que el máximo de `notas` en la API (VARCHAR(500)). */
        const val NOTES_MAX = 500
    }

    fun withServerError(error: Throwable): TripForm {
        val fields = (error as? ApiException.Http)?.fieldErrors.orEmpty()
        return copy(
            isSending = false,
            nameError = fields["nombre"] ?: nameError,
            dateError = fields["fecha"] ?: dateError,
            notesError = fields["notas"] ?: notesError,
            error = error.message ?: "No se pudo guardar el itinerario.",
        )
    }
}

data class TripsUiState(
    val isSignedIn: Boolean = false,
    val trips: UiState<List<Trip>> = UiState.Loading,
    val form: TripForm? = null,
)

/** Mis itinerarios en vista de agenda, por fecha (I3, módulo 5). */
@HiltViewModel
class TripsViewModel @Inject constructor(
    private val trips: TripRepository,
    private val auth: AuthRepository,
    private val clock: Clock,
) : ViewModel() {
    private val _uiState = MutableStateFlow(TripsUiState())
    val uiState: StateFlow<TripsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            auth.session.collect { session ->
                val signedIn = session is SessionState.SignedIn
                val changed = signedIn != _uiState.value.isSignedIn
                _uiState.update { it.copy(isSignedIn = signedIn) }
                if (signedIn && (changed || _uiState.value.trips is UiState.Loading)) load()
            }
        }
    }

    fun today(): LocalDate = java.time.Instant.ofEpochMilli(clock.currentTimeMillis())
        .atZone(java.time.ZoneId.systemDefault()).toLocalDate()

    fun load() {
        if (!_uiState.value.isSignedIn) return
        _uiState.update { it.copy(trips = UiState.Loading) }
        viewModelScope.launch {
            val result = trips.list().fold(
                onSuccess = { list ->
                    if (list.isEmpty()) {
                        UiState.Empty(
                            "Aún no tienes itinerarios",
                            "Crea uno con el día de tu visita y luego agrega lugares desde Explorar o el Mapa con «Agregar a itinerario».",
                        )
                    } else {
                        UiState.Success(list.sortedWith(compareBy(Trip::date, Trip::id)))
                    }
                },
                onFailure = { UiState.Error(it.message ?: "No se pudieron cargar tus itinerarios.") },
            )
            _uiState.update { it.copy(trips = result) }
        }
    }

    /** Al volver a la agenda (por ejemplo, tras eliminar un itinerario) se vuelve a pedir la lista. */
    fun refresh() {
        if (_uiState.value.trips !is UiState.Loading) load()
    }

    fun openCreate() = _uiState.update { it.copy(form = TripForm(date = today())) }
    fun dismissForm() = _uiState.update { it.copy(form = null) }
    fun onNameChange(value: String) = _uiState.update { s -> s.copy(form = s.form?.copy(name = value, nameError = null, error = null)) }
    fun onDateChange(value: LocalDate) = _uiState.update { s -> s.copy(form = s.form?.copy(date = value, dateError = null, error = null)) }
    fun onNotesChange(value: String) = _uiState.update { s -> s.copy(form = s.form?.copy(notes = value, notesError = null, error = null)) }

    /** Crea el itinerario y devuelve su id para abrirlo. */
    fun create(onCreated: (Int) -> Unit) {
        val form = _uiState.value.form?.validated(today()) ?: return
        if (!form.isValid || form.isSending) {
            _uiState.update { it.copy(form = form) }
            return
        }
        _uiState.update { it.copy(form = form.copy(isSending = true, error = null)) }
        viewModelScope.launch {
            trips.create(form.name, form.date, form.notes).fold(
                onSuccess = { trip ->
                    _uiState.update { it.copy(form = null) }
                    load()
                    onCreated(trip.id)
                },
                onFailure = { error -> _uiState.update { s -> s.copy(form = s.form?.withServerError(error)) } },
            )
        }
    }
}
