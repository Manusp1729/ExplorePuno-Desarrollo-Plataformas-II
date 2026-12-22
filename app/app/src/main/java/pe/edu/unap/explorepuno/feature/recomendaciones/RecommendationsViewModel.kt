package pe.edu.unap.explorepuno.feature.recomendaciones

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
import pe.edu.unap.explorepuno.domain.model.Geo
import pe.edu.unap.explorepuno.domain.model.LocationResult
import pe.edu.unap.explorepuno.domain.model.Recommendation
import pe.edu.unap.explorepuno.domain.model.RuleDescription
import pe.edu.unap.explorepuno.domain.model.geoPointOrNull
import pe.edu.unap.explorepuno.domain.repository.CommunityRepository

data class RecommendationItem(val recommendation: Recommendation, val distanceMeters: Double?)

data class RecommendationsUiState(
    val recommendations: UiState<List<RecommendationItem>> = UiState.Loading,
    val rules: List<RuleDescription> = emptyList(),
    val showRules: Boolean = false,
    /** Solo se ofrece si ya hay permiso de ubicación: esta sección no lo pide. */
    val canSortByDistance: Boolean = false,
    val sortByDistance: Boolean = false,
) {
    val visibleRecommendations: List<RecommendationItem>
        get() {
            val items = (recommendations as? UiState.Success)?.data.orEmpty()
            return if (sortByDistance) items.sortedBy { it.distanceMeters ?: Double.MAX_VALUE } else items
        }
}

/**
 * Recomendaciones (I4, módulo 7, RF-12). El servidor elige los lugares y dice por qué
 * (`GET /recomendaciones`); el teléfono solo agrega la distancia si ya hay permiso de ubicación.
 * Se ven también sin sesión, debajo de los favoritos.
 */
@HiltViewModel
class RecommendationsViewModel @Inject constructor(
    private val community: CommunityRepository,
    private val locationProvider: LocationProvider,
) : ViewModel() {
    private val _uiState = MutableStateFlow(RecommendationsUiState())
    val uiState: StateFlow<RecommendationsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() = loadRecommendations(keepVisible = false)

    /** Al volver a la pestaña o tras quitar un favorito: lo que ya se ve sigue en pantalla, también sin red. */
    fun refresh() {
        val state = _uiState.value
        if (state.recommendations !is UiState.Loading) loadRecommendations(keepVisible = state.recommendations !is UiState.Error)
    }

    private fun loadRecommendations(keepVisible: Boolean) {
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
}
