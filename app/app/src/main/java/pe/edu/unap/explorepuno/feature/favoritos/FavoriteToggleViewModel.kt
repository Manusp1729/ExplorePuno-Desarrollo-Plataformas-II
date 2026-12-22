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
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.repository.AuthRepository
import pe.edu.unap.explorepuno.domain.repository.CommunityRepository

data class FavoriteToggleUiState(
    val favoriteIds: Set<Int> = emptySet(),
    val pendingId: Int? = null,
    val error: String? = null,
)

/** Estrella de favorito en la ficha (I4, RF-09). El cambio se guarda en el servidor. */
@HiltViewModel
class FavoriteToggleViewModel @Inject constructor(
    private val community: CommunityRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(FavoriteToggleUiState())
    val uiState: StateFlow<FavoriteToggleUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { community.favoriteIds.collect { ids -> _uiState.update { it.copy(favoriteIds = ids) } } }
        // Con cada sesión nueva se lee la lista del servidor (puede ser otra cuenta).
        viewModelScope.launch {
            auth.session.collect { session ->
                if (session == SessionState.Loading) return@collect
                val userId = (session as? SessionState.SignedIn)?.user?.id
                community.useAccount(userId)
                if (userId != null) community.favorites()
            }
        }
    }

    fun toggle(placeId: Int) {
        if (_uiState.value.pendingId != null) return
        val favorite = placeId !in _uiState.value.favoriteIds
        _uiState.update { it.copy(pendingId = placeId, error = null) }
        viewModelScope.launch {
            val result = community.setFavorite(placeId, favorite)
            _uiState.update {
                it.copy(pendingId = null, error = result.exceptionOrNull()?.let { e -> e.message ?: "No se pudo guardar el favorito." })
            }
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}
