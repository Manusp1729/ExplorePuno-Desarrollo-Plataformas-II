package pe.edu.unap.explorepuno.feature.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.edu.unap.explorepuno.core.location.LocationProvider
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.CatalogPlace
import pe.edu.unap.explorepuno.domain.model.Geo
import pe.edu.unap.explorepuno.domain.model.LocationResult
import pe.edu.unap.explorepuno.domain.model.Recommendation
import pe.edu.unap.explorepuno.domain.model.RuleDescription
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.model.geoPointOrNull
import pe.edu.unap.explorepuno.domain.repository.AuthRepository
import pe.edu.unap.explorepuno.domain.repository.CommunityRepository

data class RecommendationItem(val recommendation: Recommendation, val distanceMeters: Double?)

data class FavoritesUiState(
    val isSignedIn: Boolean = false,
    val favorites: UiState<List<CatalogPlace>> = UiState.Loading,
    val recommendations: UiState<List<RecommendationItem>> = UiState.Loading,
    val rules: List<RuleDescription> = emptyList(),
    val showRules: Boolean = false,
    /** Solo se ofrece si ya hay permiso de ubicación: esta pantalla no lo pide. */
    val canSortByDistance: Boolean = false,
    val sortByDistance: Boolean = false,
    val actionError: String? = null,
) {
    val visibleRecommendations: List<RecommendationItem>
        get() {
            val items = (recommendations as? UiState.Success)?.data.orEmpty()
            return if (sortByDistance) items.sortedBy { it.distanceMeters ?: Double.MAX_VALUE } else items
        }
}

/** Pestaña Favoritos (I4, RF-09, RF-12, CA-05): favoritos del servidor y recomendaciones con su motivo. */
@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val community: CommunityRepository,
    private val locationProvider: LocationProvider,
    auth: AuthRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(FavoritesUiState())
    val uiState: StateFlow<FavoritesUiState> = _uiState.asStateFlow()

    private var started = false

    init {
        viewModelScope.launch {
            auth.session.collect { session ->
                val signedIn = session is SessionState.SignedIn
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
        loadRecommendations()
    }

    /**
     * Al volver a la pestaña (por ejemplo, tras guardar un lugar en su ficha) se vuelve a pedir todo.
     * Lo que ya se ve sigue en pantalla mientras llega la respuesta, y también si no hay red.
     */
    fun refresh() {
        val state = _uiState.value
        if (state.isSignedIn && state.favorites !is UiState.Loading) loadFavorites(keepVisible = state.favorites !is UiState.Error)
        if (state.recommendations !is UiState.Loading) {
            loadRecommendations(keepVisible = state.recommendations !is UiState.Error)
        }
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

    private fun loadRecommendations(keepVisible: Boolean = false) {
        if (!keepVisible) _uiState.update { it.copy(recommendations = UiState.Loading) }
        viewModelScope.launch {
            community.recommendations(size = 10).fold(
                onSuccess = { recs ->
                    // La cercanía se calcula aquí, en el teléfono: la posición no se envía (RNF-06).
                    val origin = if (locationProvider.hasPermission()) {
                        (locationProvider.currentLocation() as? LocationResult.Found)?.point
                    } else {
                        null
                    }
                    val items = recs.items.map { rec ->
                        RecommendationItem(rec, origin?.let { o -> rec.place.geoPointOrNull()?.let { Geo.distanceMeters(o, it) } })
                    }
                    _uiState.update {
                        it.copy(
                            recommendations = if (items.isEmpty()) {
                                UiState.Empty("Sin recomendaciones", "Cuando haya lugares publicados aparecerán aquí.")
                            } else {
                                UiState.Success(items)
                            },
                            rules = recs.rules,
                            canSortByDistance = origin != null,
                            sortByDistance = it.sortByDistance && origin != null,
                        )
                    }
                },
                onFailure = { error ->
                    if (keepVisible) return@launch
                    _uiState.update { it.copy(recommendations = UiState.Error(error.message ?: "No se pudieron cargar las recomendaciones.")) }
                },
            )
        }
    }

    fun toggleRules() = _uiState.update { it.copy(showRules = !it.showRules) }
    fun toggleSortByDistance() = _uiState.update { it.copy(sortByDistance = it.canSortByDistance && !it.sortByDistance) }
    fun clearError() = _uiState.update { it.copy(actionError = null) }

    /** Quita de favoritos; si falla, la lista no cambia y se explica por qué. */
    fun remove(placeId: Int) {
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
                    loadRecommendations()
                },
                onFailure = { error -> _uiState.update { it.copy(actionError = error.message ?: "No se pudo quitar.") } },
            )
        }
    }
}
