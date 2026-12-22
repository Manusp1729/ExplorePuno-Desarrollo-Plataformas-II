package pe.edu.unap.explorepuno.feature.favoritos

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
import pe.edu.unap.explorepuno.domain.model.CatalogPlace
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.repository.AuthRepository
import pe.edu.unap.explorepuno.domain.repository.CommunityRepository

data class FavoritesUiState(
    val isSignedIn: Boolean = false,
    val favorites: UiState<List<CatalogPlace>> = UiState.Loading,
    val actionError: String? = null,
)

/**
 * Favoritos (I4, módulo 7, RF-09, CA-05): la lista vive en el servidor, así sigue ahí tras cerrar la app.
 * Las recomendaciones de la misma pestaña tienen su propio ViewModel en feature/recomendaciones.
 */
@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val community: CommunityRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(FavoritesUiState())
    val uiState: StateFlow<FavoritesUiState> = _uiState.asStateFlow()

    private var started = false

    init {
        viewModelScope.launch {
            auth.session.collect { session ->
                val signedIn = session is SessionState.SignedIn
                if (session != SessionState.Loading) community.useAccount((session as? SessionState.SignedIn)?.user?.id)
                if (!started || signedIn != _uiState.value.isSignedIn) {
                    started = true
                    _uiState.update { it.copy(isSignedIn = signedIn) }
                    load()
                }
            }
        }
    }

    fun load() {
        if (_uiState.value.isSignedIn) loadFavorites()
    }

    /**
     * Al volver a la pestaña (por ejemplo, tras guardar un lugar en su ficha) se vuelve a pedir la lista.
     * Lo que ya se ve sigue en pantalla mientras llega la respuesta, y también si no hay red.
     */
    fun refresh() {
        val state = _uiState.value
        if (state.isSignedIn && state.favorites !is UiState.Loading) loadFavorites(keepVisible = state.favorites !is UiState.Error)
    }

    private fun loadFavorites(keepVisible: Boolean = false) {
        if (!keepVisible) _uiState.update { it.copy(favorites = UiState.Loading) }
        viewModelScope.launch {
            val result = community.favorites().fold(
                onSuccess = { list ->
                    if (list.isEmpty()) {
                        UiState.Empty("Todavía no tienes favoritos", "Toca ☆ en la ficha de un lugar para guardarlo aquí.")
                    } else {
                        UiState.Success(list)
                    }
                },
                onFailure = { UiState.Error(it.message ?: "No se pudieron cargar tus favoritos.") },
            )
            if (keepVisible && result is UiState.Error) return@launch
            _uiState.update { it.copy(favorites = result) }
        }
    }

    fun clearError() = _uiState.update { it.copy(actionError = null) }

    /**
     * Quita de favoritos; si falla, la lista no cambia y se explica por qué.
     * [onRemoved] avisa a la pantalla para que las recomendaciones se actualicen (dependen de los favoritos).
     */
    fun remove(placeId: Int, onRemoved: () -> Unit = {}) {
        viewModelScope.launch {
            community.setFavorite(placeId, favorite = false).fold(
                onSuccess = {
                    _uiState.update { state ->
                        val rest = (state.favorites as? UiState.Success)?.data.orEmpty().filterNot { it.id == placeId }
                        state.copy(
                            favorites = if (rest.isEmpty()) {
                                UiState.Empty("Todavía no tienes favoritos", "Toca ☆ en la ficha de un lugar para guardarlo aquí.")
                            } else {
                                UiState.Success(rest)
                            },
                        )
                    }
                    onRemoved()
                },
                onFailure = { error -> _uiState.update { it.copy(actionError = error.message ?: "No se pudo quitar.") } },
            )
        }
    }
}
