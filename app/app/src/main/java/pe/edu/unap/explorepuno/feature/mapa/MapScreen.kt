package pe.edu.unap.explorepuno.feature.mapa

import android.Manifest
import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint as OsmPoint
import org.osmdroid.views.MapView
import org.osmdroid.util.BoundingBox
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import pe.edu.unap.explorepuno.BuildConfig
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.domain.model.Geo
import pe.edu.unap.explorepuno.domain.model.GeoPoint
import pe.edu.unap.explorepuno.domain.model.PlaceType

private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

/** Pestaña Mapa (I3, boceto P-07): mapa y lista de lugares, con la ubicación solo si se da permiso. */
@Composable
fun MapRoute(
    onOpenPlace: (Int) -> Unit,
    viewModel: MapViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // El permiso se pide en contexto: cuando la persona toca "Usar mi ubicación", no al abrir la app.
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        viewModel.onPermissionResult(result.values.any { it })
    }
    MapScreen(
        uiState = uiState,
        onRequestLocation = {
            if (uiState.locationStatus == LocationStatus.NOT_REQUESTED || uiState.locationStatus == LocationStatus.PERMISSION_DENIED) {
                permissionLauncher.launch(LOCATION_PERMISSIONS)
            } else {
                viewModel.locate()
            }
        },
        onRetry = viewModel::load,
        onTypeSelected = viewModel::onTypeSelected,
        onToggleList = viewModel::toggleList,
        onSelect = viewModel::select,
        onOpenPlace = onOpenPlace,
    )
}

@Composable
fun MapScreen(
    uiState: MapUiState,
    onRequestLocation: () -> Unit,
    onRetry: () -> Unit,
    onTypeSelected: (PlaceType?) -> Unit,
    onToggleList: () -> Unit,
    onSelect: (Int?) -> Unit,
    onOpenPlace: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (uiState.tripName != null) {
                Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(uiState.tripName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${uiState.visiblePlaces.size} paradas en orden de visita",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                val options = listOf(null to "Todos", PlaceType.ATRACTIVO to "Atractivos", PlaceType.NEGOCIO to "Negocios")
                LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(options, key = { it.second }) { (type, label) ->
                        FilterChip(selected = uiState.typeFilter == type, onClick = { onTypeSelected(type) }, label = { Text(label) })
                    }
                }
            }
            TextButton(onClick = onToggleList, modifier = Modifier.testTag("mapa_alternar_lista")) {
                Text(if (uiState.showList) "Ver mapa" else "Ver lista")
            }
        }
        LocationBanner(status = uiState.locationStatus, onRequestLocation = onRequestLocation)

        UiStateContent(state = uiState.places, onRetry = onRetry, loadingMessage = "Cargando el mapa…") {
            if (uiState.showList) {
                PlaceList(places = uiState.visiblePlaces, onOpenPlace = onOpenPlace)
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    OsmMap(
                        places = uiState.visiblePlaces,
                        userLocation = uiState.userLocation,
                        selectedId = uiState.selectedId,
                        focus = uiState.focused,
                        isRoute = uiState.isTripRoute,
                        onSelect = onSelect,
                        modifier = Modifier.fillMaxSize().testTag("mapa_osm"),
                    )
                    if (uiState.focusNotFound) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.align(Alignment.TopCenter).padding(12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                        ) {
                            Text(
                                "Este lugar todavía no tiene una ubicación publicada en el mapa.",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    uiState.selected?.let { selected ->
                        SelectedPlaceCard(
                            place = selected,
                            openLabel = if (selected.place.id == uiState.focusId) "Volver a la ficha" else "Ver ficha",
                            onOpen = { onOpenPlace(selected.place.id) },
                            onClose = { onSelect(null) },
                            modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Explica cada estado de la ubicación (CA-03: permiso concedido o denegado; sin señal). */
@Composable
private fun LocationBanner(status: LocationStatus, onRequestLocation: () -> Unit) {
    val (message, action) = when (status) {
        LocationStatus.NOT_REQUESTED ->
            "Puedes ver qué tan lejos está cada lugar. Tu ubicación no sale del teléfono." to "Usar mi ubicación"
        LocationStatus.LOCATING -> "Buscando tu ubicación…" to null
        LocationStatus.FOUND -> "Distancias desde tu ubicación actual." to "Actualizar"
        LocationStatus.PERMISSION_DENIED ->
            "Sin permiso de ubicación. El mapa funciona igual, pero sin distancias." to "Dar permiso"
        LocationStatus.DISABLED -> "La ubicación del teléfono está apagada. Actívala en Ajustes." to "Reintentar"
        LocationStatus.NO_SIGNAL -> "No llegó señal de ubicación. Prueba al aire libre." to "Reintentar"
    }
    Surface(
        color = if (status == LocationStatus.FOUND) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag("mapa_estado_ubicacion"),
        shape = MaterialTheme.shapes.small,
    ) {
        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (status == LocationStatus.LOCATING) {
                CircularProgressIndicator(modifier = Modifier.padding(end = 8.dp).size(20.dp), strokeWidth = 2.dp)
            }
            Text(message, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            if (action != null) {
                TextButton(onClick = onRequestLocation, modifier = Modifier.testTag("mapa_usar_ubicacion")) { Text(action) }
            }
        }
    }
}

@Composable
private fun PlaceList(places: List<MapPlace>, onOpenPlace: (Int) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("mapa_lista"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(places, key = { it.place.id }) { item ->
            Card(modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "Abrir ficha") { onOpenPlace(item.place.id) }) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(item.order?.let { "$it. ${item.place.name}" } ?: item.place.name, fontWeight = FontWeight.Bold)
                    Text(
                        listOfNotNull(item.place.type.label, item.place.category?.name, item.place.district).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    item.distanceMeters?.let { Text("A ${Geo.formatDistance(it)} de ti", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }
}

@Composable
private fun SelectedPlaceCard(
    place: MapPlace,
    openLabel: String,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth().testTag("mapa_seleccion")) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                place.order?.let { "Parada $it · ${place.place.name}" } ?: place.place.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                listOfNotNull(place.place.type.label, place.place.category?.name, place.place.district).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                place.distanceMeters?.let { "A ${Geo.formatDistance(it)} de tu ubicación (en línea recta)" }
                    ?: "Activa tu ubicación para ver la distancia.",
                style = MaterialTheme.typography.labelLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpen) { Text(openLabel) }
                OutlinedButton(onClick = onClose) { Text("Cerrar") }
            }
        }
    }
}

/**
 * MapView de osmdroid dentro de Compose. Los marcadores se rehacen cuando cambian los lugares o la selección;
 * el seleccionado se dibuja al final para quedar encima. Con [focus] (desde la ficha) se centra una vez en
 * ese lugar con más acercamiento y no salta luego a la posición del usuario.
 */
@Composable
private fun OsmMap(
    places: List<MapPlace>,
    userLocation: GeoPoint?,
    selectedId: Int?,
    focus: MapPlace?,
    isRoute: Boolean,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val routeColor = MaterialTheme.colorScheme.primary.toArgb()
    val routeTextColor = MaterialTheme.colorScheme.onPrimary.toArgb()
    val userColor = MaterialTheme.colorScheme.primary.toArgb()
    val selectedColor = MaterialTheme.colorScheme.tertiary.toArgb()
    val mapView = remember { createMapView(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }
    val centeredOnUser = remember { booleanArrayOf(false) }
    val centeredOnFocus = remember { booleanArrayOf(false) }
    val fittedRoute = remember { booleanArrayOf(false) }

    // clipToBounds: osmdroid dibuja teselas fuera de su vista si se acerca antes del primer layout
    // (pasa al abrir centrado desde la ficha) y taparía los filtros y el aviso de ubicación.
    AndroidView(factory = { mapView }, modifier = modifier.clipToBounds()) { map ->
        map.overlays.clear()
        // Recorrido de un itinerario: una línea que une las paradas en orden, debajo de los marcadores.
        if (isRoute && places.size > 1) {
            map.overlays.add(
                Polyline(map).apply {
                    setPoints(places.sortedBy { it.order }.map { OsmPoint(it.point.latitude, it.point.longitude) })
                    outlinePaint.color = routeColor
                    outlinePaint.strokeWidth = 8f * context.resources.displayMetrics.density / 2
                    setOnClickListener { _, _, _ -> false }
                },
            )
        }
        places.sortedBy { it.place.id == selectedId }.forEach { item ->
            val marker = Marker(map).apply {
                position = OsmPoint(item.point.latitude, item.point.longitude)
                title = item.place.name
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                val order = item.order
                if (order != null) {
                    title = "$order. ${item.place.name}"
                    icon = numberedMarker(context, order, if (item.place.id == selectedId) selectedColor else routeColor, routeTextColor)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                } else if (item.place.id == selectedId) {
                    icon = tinted(icon, selectedColor)
                }
                setOnMarkerClickListener { _, _ ->
                    onSelect(item.place.id)
                    true
                }
            }
            map.overlays.add(marker)
        }
        userLocation?.let { point ->
            map.overlays.add(
                Marker(map).apply {
                    position = OsmPoint(point.latitude, point.longitude)
                    title = "Tu ubicación"
                    icon = tinted(icon, userColor)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    setOnMarkerClickListener { _, _ -> true }
                },
            )
            if (!centeredOnUser[0] && focus == null && !isRoute) {
                map.controller.animateTo(OsmPoint(point.latitude, point.longitude))
                centeredOnUser[0] = true
            }
        }
        if (isRoute && places.isNotEmpty() && !fittedRoute[0]) {
            fittedRoute[0] = true
            val points = places.map { OsmPoint(it.point.latitude, it.point.longitude) }
            // Encuadra todas las paradas; con una sola, se acerca a ella. Espera al primer layout para conocer el tamaño.
            val fit = {
                if (points.size == 1) {
                    map.controller.setZoom(FOCUS_ZOOM)
                    map.controller.setCenter(points.first())
                } else {
                    map.zoomToBoundingBox(BoundingBox.fromGeoPoints(points), false, (48 * context.resources.displayMetrics.density).toInt())
                }
            }
            if (map.width > 0 && map.height > 0) fit() else map.addOnFirstLayoutListener { _, _, _, _, _ -> fit() }
            map.contentDescription = "Mapa del recorrido con ${points.size} paradas numeradas. Usa Ver lista para leerlas en orden."
        }
        if (focus != null && !centeredOnFocus[0]) {
            map.controller.setZoom(FOCUS_ZOOM)
            map.controller.setCenter(OsmPoint(focus.point.latitude, focus.point.longitude))
            map.contentDescription = "Mapa centrado en ${focus.place.name}. Usa Ver lista para una lista accesible."
            centeredOnFocus[0] = true
        }
        map.invalidate()
    }
}

/** Acercamiento al abrir un lugar desde su ficha: se ven las calles alrededor (la pestaña abre en 13). */
private const val FOCUS_ZOOM = 16.0

/** Círculo con el número de parada, para leer el orden del recorrido sobre el mapa. */
private fun numberedMarker(context: Context, number: Int, fill: Int, text: Int): android.graphics.drawable.Drawable {
    val density = context.resources.displayMetrics.density
    val size = (34 * density).toInt()
    val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    paint.color = AndroidColor.WHITE
    canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
    paint.color = fill
    canvas.drawCircle(size / 2f, size / 2f, size / 2f - 2.5f * density, paint)
    paint.color = text
    paint.textSize = 15 * density
    paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
    paint.textAlign = android.graphics.Paint.Align.CENTER
    canvas.drawText(number.toString(), size / 2f, size / 2f - (paint.descent() + paint.ascent()) / 2, paint)
    return android.graphics.drawable.BitmapDrawable(context.resources, bitmap)
}

private fun tinted(icon: android.graphics.drawable.Drawable?, color: Int): android.graphics.drawable.Drawable? =
    icon?.constantState?.newDrawable()?.mutate()?.apply { setTint(color) } ?: icon

private fun createMapView(context: Context): MapView {
    // La política de OpenStreetMap pide identificar la app; las teselas se guardan en la caché de la app.
    Configuration.getInstance().apply {
        userAgentValue = "ExplorePuno/${BuildConfig.VERSION_NAME} (${context.packageName})"
        osmdroidBasePath = context.cacheDir
        osmdroidTileCache = java.io.File(context.cacheDir, "osm-tiles")
    }
    return MapView(context).apply {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        isTilesScaledToDpi = true
        controller.setZoom(13.0)
        controller.setCenter(OsmPoint(Geo.PUNO_CENTER.latitude, Geo.PUNO_CENTER.longitude))
        minZoomLevel = 5.0
        setBackgroundColor(AndroidColor.LTGRAY)
        contentDescription = "Mapa de Puno con los atractivos y negocios. Usa Ver lista para una lista accesible."
    }
}
