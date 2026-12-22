package pe.edu.unap.explorepuno.feature.mapa

import androidx.lifecycle.SavedStateHandle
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
import pe.edu.unap.explorepuno.domain.model.GeoPoint
import pe.edu.unap.explorepuno.domain.model.LocationResult
import pe.edu.unap.explorepuno.domain.model.PlaceType
import pe.edu.unap.explorepuno.domain.model.geoPointOrNull
import pe.edu.unap.explorepuno.domain.repository.CatalogRepository

/** Estado del permiso y de la posición, para explicar cada caso en pantalla (CA-03, RNF-06). */
enum class LocationStatus {
    /** Todavía no se pidió: el mapa funciona igual, centrado en Puno. */
    NOT_REQUESTED,
    LOCATING,
    FOUND,
    PERMISSION_DENIED,
    DISABLED,
    NO_SIGNAL,
}

data class MapPlace(val place: CatalogPlace, val point: GeoPoint, val distanceMeters: Double?)

data class MapUiState(
    val places: UiState<List<MapPlace>> = UiState.Loading,
    val typeFilter: PlaceType? = null,
    val showList: Boolean = false,
    val selectedId: Int? = null,
    val userLocation: GeoPoint? = null,
    val locationStatus: LocationStatus = LocationStatus.NOT_REQUESTED,
    /** Lugar que pidió la ficha con «Ver ubicación»; null en la pestaña Mapa. */
    val focusId: Int? = null,
) {
    val visiblePlaces: List<MapPlace>
        get() = (places as? UiState.Success)?.data.orEmpty().filter { typeFilter == null || it.place.type == typeFilter }

    val selected: MapPlace? get() = visiblePlaces.firstOrNull { it.place.id == selectedId }

    /** El lugar pedido, si está publicado y tiene coordenadas: el mapa se centra en él. */
    val focused: MapPlace? get() = (places as? UiState.Success)?.data?.firstOrNull { it.place.id == focusId }

    /** Se pidió un lugar pero no está en el mapa (sin publicar o sin coordenadas): se avisa en vez de fallar. */
    val focusNotFound: Boolean get() = focusId != null && places is UiState.Success && focused == null
}

/**
 * Mapa y lista de lugares (I3, módulo 4, RF-05, RF-06). La ubicación se queda en el dispositivo.
 *
 * Sirve a dos rutas: la pestaña `Mapa` y `UbicacionLugar(lugarId)` (desde la ficha). En la segunda,
 * `lugarId` llega por [SavedStateHandle] y ese lugar empieza seleccionado; la pestaña no lo trae.
 */
@HiltViewModel
class MapViewModel @Inject constructor(
    private val catalog: CatalogRepository,
    private val locationProvider: LocationProvider,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val focusId: Int? = savedStateHandle.get<Int>(FOCUS_ARG)
    private val _uiState = MutableStateFlow(MapUiState(selectedId = focusId, focusId = focusId))
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    private var loadedPlaces: List<CatalogPlace> = emptyList()
    private var loaded = false

    init {
        load()
        // Si el permiso ya se dio antes, se busca la posición sin volver a preguntar.
        if (locationProvider.hasPermission()) locate()
    }

    fun load() {
        _uiState.update { it.copy(places = UiState.Loading) }
        viewModelScope.launch {
            catalog.allPlaces().fold(
                onSuccess = { places ->
                    loadedPlaces = places
                    loaded = true
                    publish()
                },
                onFailure = { error ->
                    _uiState.update { it.copy(places = UiState.Error(error.message ?: "No se pudieron cargar los lugares.")) }
                },
            )
        }
    }

    /** Se llama después de que la persona responde al diálogo de permiso. */
    fun onPermissionResult(granted: Boolean) {
        if (granted) {
            locate()
        } else {
            _uiState.update { it.copy(locationStatus = LocationStatus.PERMISSION_DENIED) }
        }
    }

    fun locate() {
        if (_uiState.value.locationStatus == LocationStatus.LOCATING) return
        _uiState.update { it.copy(locationStatus = LocationStatus.LOCATING) }
        viewModelScope.launch {
            val status = when (val result = locationProvider.currentLocation()) {
                is LocationResult.Found -> {
                    _uiState.update { it.copy(userLocation = result.point) }
                    LocationStatus.FOUND
                }
                LocationResult.PermissionDenied -> LocationStatus.PERMISSION_DENIED
                LocationResult.Disabled -> LocationStatus.DISABLED
                LocationResult.NoSignal -> LocationStatus.NO_SIGNAL
            }
            _uiState.update { it.copy(locationStatus = status) }
            publish()
        }
    }

    fun onTypeSelected(type: PlaceType?) = _uiState.update { state ->
        val keepSelection = state.selected?.place?.type?.let { type == null || it == type } ?: false
        state.copy(typeFilter = type, selectedId = state.selectedId.takeIf { keepSelection })
    }

    fun toggleList() = _uiState.update { it.copy(showList = !it.showList) }

    fun select(placeId: Int?) = _uiState.update { it.copy(selectedId = placeId) }

    companion object {
        /** Igual que la propiedad de la ruta `UbicacionLugar(lugarId)` en Rutas.kt. */
        const val FOCUS_ARG = "lugarId"
    }

    /** Calcula las distancias con la posición actual y ordena la lista por cercanía. */
    private fun publish() {
        // Si la posición llega antes que los lugares, la lista se arma cuando terminen de cargar.
        if (!loaded) return
        val origin = _uiState.value.userLocation
        val mapped = loadedPlaces.mapNotNull { place ->
            val point = place.geoPointOrNull() ?: return@mapNotNull null
            MapPlace(place, point, origin?.let { Geo.distanceMeters(it, point) })
        }.let { list -> if (origin == null) list.sortedBy { it.place.name } else list.sortedBy { it.distanceMeters } }
        _uiState.update {
            it.copy(
                places = if (mapped.isEmpty()) {
                    UiState.Empty("Sin lugares en el mapa", "Todavía no hay lugares publicados con ubicación.")
                } else {
                    UiState.Success(mapped)
                },
            )
        }
    }
}
