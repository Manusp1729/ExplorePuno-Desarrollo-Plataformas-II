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
    /** Android ya no vuelve a preguntar: solo se puede cambiar en los Ajustes de la app. */
    PERMISSION_BLOCKED,
    DISABLED,
    NO_SIGNAL,
}

/** [order] es el número de parada cuando el mapa muestra un itinerario; null en el mapa general. */
data class MapPlace(val place: CatalogPlace, val point: GeoPoint, val distanceMeters: Double?, val order: Int? = null)

/** Qué parte del mapa se está viendo. Se guarda para volver al mismo lugar. */
data class MapCamera(val center: GeoPoint, val zoom: Double) {
    companion object {
        val INITIAL = MapCamera(Geo.PUNO_CENTER, 14.5)
    }
}

data class MapUiState(
    val places: UiState<List<MapPlace>> = UiState.Loading,
    val typeFilter: PlaceType? = null,
    val showList: Boolean = false,
    val selectedId: Int? = null,
    val userLocation: GeoPoint? = null,
    val locationStatus: LocationStatus = LocationStatus.NOT_REQUESTED,
    /** La persona cerró el aviso de ubicación; vuelve a salir si el estado cambia. */
    val noticeDismissed: Boolean = false,
    /** Punto al que el mapa debe moverse una vez. */
    val moveTo: MapCamera? = null,
    /** Lugar que pidió la ficha con «Ver ubicación»; null en la pestaña Mapa. */
    val focusId: Int? = null,
    /** Itinerario cuyo recorrido se muestra; null en la pestaña Mapa y en «Ver ubicación». */
    val tripId: Int? = null,
    val tripName: String? = null,
    /** Paradas que no salen en el mapa porque su lugar no tiene coordenadas o ya no está publicado. */
    val stopsOffMap: Int = 0,
) {
    val isTripRoute: Boolean get() = tripId != null

    /** Distancia a la ciudad si la persona está fuera de la región; null si está cerca o no se sabe. */
    val farFromPunoMeters: Double?
        get() = userLocation?.let { Geo.distanceMeters(it, Geo.PUNO_CENTER) }?.takeIf { it > Geo.FAR_FROM_PUNO_METERS }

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
 * También sirve a `MapaItinerario(itinerarioId)`: entonces muestra solo las paradas de ese itinerario,
 * numeradas en su orden de visita.
 */
@HiltViewModel
class MapViewModel @Inject constructor(
    private val catalog: CatalogRepository,
    private val locationProvider: LocationProvider,
    private val trips: TripRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val focusId: Int? = savedState.get<Int>(FOCUS_ARG)
    private val tripId: Int? = savedState.get<Int>(TRIP_ARG)
    private val _uiState = MutableStateFlow(MapUiState(selectedId = focusId, focusId = focusId, tripId = tripId))
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    private var loadedPlaces: List<CatalogPlace> = emptyList()
    private var loaded = false

    /** Número de parada de cada lugar, igual que en el detalle del itinerario. */
    private var stopNumbers: Map<Int, Int> = emptyMap()

    init {
        load()
        // Si el permiso ya se dio antes, se busca la posición sin volver a preguntar.
        // No se mueve el mapa que la persona dejó, ni el centrado en un lugar, ni el de un recorrido.
        if (locationProvider.hasPermission()) locate(moveMap = focusId == null && tripId == null && !savedState.contains(CAMERA_KEY))
    }

    /**
     * Última vista del mapa: sobrevive a cambiar de pestaña, abrir una ficha o ver la lista.
     * La primera vez es el lugar pedido por la ficha o, si no hay, la ciudad de Puno.
     */
    val camera: MapCamera
        get() = savedState.get<DoubleArray>(CAMERA_KEY)?.let { (lat, lon, zoom) -> MapCamera(GeoPoint(lat, lon), zoom) }
            ?: _uiState.value.focused?.let { MapCamera(it.point, FOCUS_ZOOM) }
            ?: MapCamera.INITIAL

    /** Un recorrido se encuadra entero la primera vez; al volver de una ficha se respeta la vista que quedó. */
    val shouldFitRoute: Boolean get() = tripId != null && !savedState.contains(CAMERA_KEY)

    fun onCameraChanged(camera: MapCamera) {
        savedState[CAMERA_KEY] = doubleArrayOf(camera.center.latitude, camera.center.longitude, camera.zoom)
    }

    fun onMoveHandled() = _uiState.update { it.copy(moveTo = null) }

    fun load() {
        _uiState.update { it.copy(places = UiState.Loading) }
        if (tripId != null) return loadTrip(tripId)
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

    private fun loadTrip(id: Int) {
        viewModelScope.launch {
            trips.get(id).fold(
                onSuccess = { trip ->
                    stopNumbers = trip.stops.mapIndexed { index, stop -> stop.place.id to index + 1 }.toMap()
                    // Un lugar que el administrador ocultó no se muestra, igual que en el resto de la app.
                    loadedPlaces = trip.stops.filter { it.published }.map { it.place }
                    loaded = true
                    val offMap = trip.stops.size - loadedPlaces.count { it.geoPointOrNull() != null }
                    _uiState.update { it.copy(tripName = trip.name, stopsOffMap = offMap) }
                    publish()
                },
                onFailure = { error ->
                    _uiState.update { it.copy(places = UiState.Error(error.message ?: "No se pudo abrir el itinerario.")) }
                },
            )
        }
    }

    /**
     * Se llama después de que la persona responde al diálogo de permiso. Si [canAskAgain] es false,
     * Android no volverá a mostrar el diálogo y solo queda abrir los Ajustes de la app.
     */
    fun onPermissionResult(granted: Boolean, canAskAgain: Boolean = true) {
        if (granted) {
            locate()
        } else {
            val status = if (canAskAgain) LocationStatus.PERMISSION_DENIED else LocationStatus.PERMISSION_BLOCKED
            _uiState.update { it.copy(locationStatus = status, noticeDismissed = false) }
        }
    }

    /** Al volver de Ajustes: si ya hay permiso, busca la posición sin que haya que tocar nada más. */
    fun onReturnFromSettings() {
        val waiting = _uiState.value.locationStatus in
            setOf(LocationStatus.PERMISSION_DENIED, LocationStatus.PERMISSION_BLOCKED, LocationStatus.DISABLED)
        if (waiting && locationProvider.hasPermission()) locate()
    }

    fun dismissNotice() = _uiState.update { it.copy(noticeDismissed = true) }

    /** Busca la posición y, si está en la región, mueve el mapa hacia ella. */
    fun locate(moveMap: Boolean = true) {
        if (_uiState.value.locationStatus == LocationStatus.LOCATING) return
        _uiState.update { it.copy(locationStatus = LocationStatus.LOCATING, noticeDismissed = false) }
        viewModelScope.launch {
            val status = when (val result = locationProvider.currentLocation()) {
                is LocationResult.Found -> {
                    _uiState.update { state ->
                        val located = state.copy(userLocation = result.point)
                        val move = moveMap && located.farFromPunoMeters == null
                        located.copy(moveTo = if (move) MapCamera(result.point, LOCATED_ZOOM) else state.moveTo)
                    }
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

    /** Calcula las distancias con la posición actual y ordena la lista por cercanía. */
    private fun publish() {
        // Si la posición llega antes que los lugares, la lista se arma cuando terminen de cargar.
        if (!loaded) return
        val origin = _uiState.value.userLocation
        val mapped = loadedPlaces.mapNotNull { place ->
            val point = place.geoPointOrNull() ?: return@mapNotNull null
            MapPlace(place, point, origin?.let { Geo.distanceMeters(it, point) }, stopNumbers[place.id])
        }.let { list ->
            when {
                tripId != null -> list.sortedBy { it.order }
                origin == null -> list.sortedBy { it.place.name }
                else -> list.sortedBy { it.distanceMeters }
            }
        }
        _uiState.update {
            it.copy(
                places = if (mapped.isEmpty()) {
                    if (tripId != null) {
                        UiState.Empty("Sin paradas en el mapa", "Ninguna parada de este itinerario tiene una ubicación publicada.")
                    } else {
                        UiState.Empty("Sin lugares en el mapa", "Todavía no hay lugares publicados con ubicación.")
                    }
                } else {
                    UiState.Success(mapped)
                },
            )
        }
    }

    companion object {
        /** Igual que la propiedad de la ruta `UbicacionLugar(lugarId)` en Rutas.kt. */
        const val FOCUS_ARG = "lugarId"

        /** Igual que la propiedad de la ruta `MapaItinerario(itinerarioId)` en Rutas.kt. */
        const val TRIP_ARG = "itinerarioId"
        private const val CAMERA_KEY = "mapa_camara"
        private const val LOCATED_ZOOM = 15.5

        /** Al abrir un lugar desde su ficha se ven las calles de alrededor. */
        private const val FOCUS_ZOOM = 16.0
    }
}
