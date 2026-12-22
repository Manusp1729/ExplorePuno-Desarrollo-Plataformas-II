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
import pe.edu.unap.explorepuno.domain.repository.TripRepository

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

/** [order]: número de parada cuando el mapa muestra un itinerario (1, 2, 3…); null en el mapa general. */
data class MapPlace(val place: CatalogPlace, val point: GeoPoint, val distanceMeters: Double?, val order: Int? = null)

data class MapUiState(
    val places: UiState<List<MapPlace>> = UiState.Loading,
    val typeFilter: PlaceType? = null,
    val showList: Boolean = false,
    val selectedId: Int? = null,
    val userLocation: GeoPoint? = null,
    val locationStatus: LocationStatus = LocationStatus.NOT_REQUESTED,
    /** Lugar que pidió la ficha con «Ver ubicación»; null en la pestaña Mapa. */
    val focusId: Int? = null,
    /** Nombre del itinerario cuando el mapa muestra su recorrido; null en el mapa general. */
    val tripName: String? = null,
) {
    val isTripRoute: Boolean get() = tripName != null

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
 * Sirve a tres rutas: la pestaña `Mapa`; `UbicacionLugar(lugarId)` (desde la ficha), donde ese lugar
 * empieza seleccionado; y `MapaItinerario(itinerarioId)`, que muestra solo las paradas del itinerario en
 * su orden. Los ids llegan por [SavedStateHandle]; la pestaña no trae ninguno.
 */
@HiltViewModel
class MapViewModel @Inject constructor(
    private val catalog: CatalogRepository,
    private val locationProvider: LocationProvider,
    private val trips: TripRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val focusId: Int? = savedStateHandle.get<Int>(FOCUS_ARG)
    private val tripId: Int? = savedStateHandle.get<Int>(TRIP_ARG)

    /** Ids de los lugares del itinerario en orden de visita (vacío en el mapa general). */
    private var routeIds: List<Int> = emptyList()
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
            val id = tripId
            if (id != null) {
                trips.get(id).fold(
                    onSuccess = { trip ->
                        loadedPlaces = trip.stops.map { it.place }
                        routeIds = trip.stops.map { it.place.id }
                        loaded = true
                        _uiState.update { it.copy(tripName = trip.name) }
                        publish()
                    },
                    onFailure = { error ->
                        _uiState.update { it.copy(places = UiState.Error(error.message ?: "No se pudo abrir el itinerario.")) }
                    },
                )
                return@launch
            }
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

        /** Igual que la propiedad de la ruta `MapaItinerario(itinerarioId)` en Rutas.kt. */
        const val TRIP_ARG = "itinerarioId"
    }

    /** Calcula las distancias con la posición actual y ordena la lista por cercanía. */
    private fun publish() {
        // Si la posición llega antes que los lugares, la lista se arma cuando terminen de cargar.
        if (!loaded) return
        val origin = _uiState.value.userLocation
        val mapped = loadedPlaces.mapNotNull { place ->
            val point = place.geoPointOrNull() ?: return@mapNotNull null
            val order = routeIds.indexOf(place.id).takeIf { it >= 0 }?.plus(1)
            MapPlace(place, point, origin?.let { Geo.distanceMeters(it, point) }, order)
        }.let { list ->
            when {
                routeIds.isNotEmpty() -> list.sortedBy { it.order } // el recorrido se lee en orden de visita
                origin == null -> list.sortedBy { it.place.name }
                else -> list.sortedBy { it.distanceMeters }
            }
        }
        _uiState.update {
            it.copy(
                places = if (mapped.isEmpty() && tripId != null) {
                    UiState.Empty("Sin paradas en el mapa", "Este itinerario todavía no tiene lugares con ubicación.")
                } else if (mapped.isEmpty()) {
                    UiState.Empty("Sin lugares en el mapa", "Todavía no hay lugares publicados con ubicación.")
                } else {
                    UiState.Success(mapped)
                },
            )
        }
    }
}
