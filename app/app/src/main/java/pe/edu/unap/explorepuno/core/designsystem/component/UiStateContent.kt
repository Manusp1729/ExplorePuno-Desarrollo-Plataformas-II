package pe.edu.unap.explorepuno.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import pe.edu.unap.explorepuno.core.ui.UiState

/**
 * Componente común de RF-15: dibuja carga, vacío y error con el mismo estilo en toda la app,
 * y deja el éxito a la pantalla.
 *
 * ```
 * UiStateContent(state = uiState, onRetry = viewModel::refresh) { lugares -> ListaDeLugares(lugares) }
 * ```
 */
@Composable
fun <T> UiStateContent(
    state: UiState<T>,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    loadingMessage: String = "Cargando…",
    emptyActionLabel: String? = null,
    onEmptyAction: (() -> Unit)? = null,
    content: @Composable (T) -> Unit,
) {
    when (state) {
        UiState.Loading -> LoadingState(modifier = modifier, message = loadingMessage)
        is UiState.Empty -> EmptyState(
            title = state.title,
            message = state.message,
            modifier = modifier,
            actionLabel = emptyActionLabel,
            onAction = onEmptyAction,
        )
        is UiState.Error -> ErrorState(message = state.message, onRetry = onRetry, modifier = modifier)
        is UiState.Success -> content(state.data)
    }
}
