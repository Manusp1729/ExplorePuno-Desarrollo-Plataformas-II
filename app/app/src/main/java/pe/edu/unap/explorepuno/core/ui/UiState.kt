package pe.edu.unap.explorepuno.core.ui

/**
 * Estados comunes de una pantalla (RF-15): carga, vacío, error y éxito.
 * Cada ViewModel expone un `StateFlow<UiState<T>>` y la pantalla lo dibuja con `UiStateContent`.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>

    /** No hay datos que mostrar (lista vacía, sin favoritos, etc.). */
    data class Empty(val title: String, val message: String) : UiState<Nothing>

    data class Error(val message: String) : UiState<Nothing>

    data class Success<T>(val data: T) : UiState<T>
}

/** Convierte un [Result] en [UiState]; [isEmpty] decide cuándo un éxito se muestra como vacío. */
fun <T> Result<T>.toUiState(
    emptyTitle: String = "Sin resultados",
    emptyMessage: String = "Todavía no hay nada que mostrar.",
    isEmpty: (T) -> Boolean = { (it as? Collection<*>)?.isEmpty() == true },
): UiState<T> = fold(
    onSuccess = { data -> if (isEmpty(data)) UiState.Empty(emptyTitle, emptyMessage) else UiState.Success(data) },
    onFailure = { error -> UiState.Error(error.message ?: "Ocurrió un error inesperado.") },
)
