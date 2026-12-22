package pe.edu.unap.explorepuno.feature.administracion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.core.ui.toUiState
/**
 * Lo común a las cuatro pestañas: una lista, un aviso de lo último que pasó y el id de la fila
 * que se está guardando (para desactivar sus botones mientras tanto).
 */
abstract class AdminTabViewModel<T> : ViewModel() {
    private val _items = MutableStateFlow<UiState<List<T>>>(UiState.Loading)
    val items: StateFlow<UiState<List<T>>> = _items.asStateFlow()

    private val _busyId = MutableStateFlow<Int?>(null)
    val busyId: StateFlow<Int?> = _busyId.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    protected abstract val emptyTitle: String
    protected abstract val emptyMessage: String
    protected abstract suspend fun fetch(): Result<List<T>>

    fun load() {
        _items.value = UiState.Loading
        viewModelScope.launch { _items.value = fetch().toUiState(emptyTitle, emptyMessage) }
    }

    /** Al volver a la pestaña se relee: otro administrador o un responsable pudo cambiar algo. */
    open fun refresh() {
        if (_items.value !is UiState.Loading) load()
    }

    fun clearMessage() {
        _message.value = null
    }

    protected fun showMessage(text: String) {
        _message.value = text
    }

    /**
     * Ejecuta una acción sobre la fila [id]; si sale bien muestra [done] y vuelve a leer la lista,
     * si falla muestra el mensaje del servidor (por ejemplo, el 409 al quitarse el propio rol).
     */
    protected fun act(id: Int, done: String, block: suspend () -> Result<*>) {
        if (_busyId.value != null) return
        _busyId.value = id
        viewModelScope.launch {
            block().fold(
                onSuccess = {
                    _message.value = done
                    _items.value = fetch().toUiState(emptyTitle, emptyMessage)
                },
                onFailure = { error -> _message.value = error.message ?: "No se pudo completar la acción." },
            )
            _busyId.value = null
        }
    }
}

/** Diálogo que pide un motivo antes de ocultar una reseña o rechazar una solicitud. */
data class ReasonDialog(val targetId: Int, val title: String, val reason: String = "", val error: String? = null)

// ---------------------------------------------------------------- Usuarios
