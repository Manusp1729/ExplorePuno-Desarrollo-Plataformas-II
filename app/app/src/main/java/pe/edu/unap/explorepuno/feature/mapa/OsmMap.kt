package pe.edu.unap.explorepuno.feature.mapa

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File
import kotlin.math.floor
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint as OsmPoint
import org.osmdroid.util.TileSystem
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import pe.edu.unap.explorepuno.BuildConfig
import pe.edu.unap.explorepuno.core.designsystem.travel.categoryStyle
import pe.edu.unap.explorepuno.domain.model.GeoPoint

/**
 * MapView de osmdroid dentro de Compose, con marcadores por categoría y grupos cuando se enciman.
 * Con [route], los lugares son las paradas de un itinerario: van numerados, unidos por una línea en su
 * orden y sin agrupar. Con [fitToPlaces], el mapa se encuadra una vez para que se vean todos.
 */
@Composable
fun OsmMap(
    places: List<MapPlace>,
    userLocation: GeoPoint?,
    selectedId: Int?,
    initialCamera: MapCamera,
    moveTo: MapCamera?,
    onMoveHandled: () -> Unit,
    onCameraChanged: (MapCamera) -> Unit,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    route: Boolean = false,
    fitToPlaces: Boolean = false,
) {
    val context = LocalContext.current
    val mapView = remember { createMapView(context, initialCamera) }
    val markers = remember { MarkerFactory(context) }
    val groupColor = MaterialTheme.colorScheme.primary.toArgb()
    val groupRadius = with(LocalDensity.current) { 44.dp.toPx() }.toDouble()
    val routeWidth = with(LocalDensity.current) { 4.dp.toPx() }
    val saveCamera by rememberUpdatedState { onCameraChanged(mapView.camera()) }
    val select by rememberUpdatedState(onSelect)
    // Los grupos solo se recalculan cada medio nivel de zoom, no en cada cuadro del gesto.
    var zoomStep by remember { mutableIntStateOf(zoomStepOf(initialCamera.zoom)) }
    var fitted by remember { mutableStateOf(!fitToPlaces) }
    val fitPadding = with(LocalDensity.current) { 56.dp.roundToPx() }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    saveCamera()
                    mapView.onPause()
                }
                else -> Unit
            }
        }
        val listener = object : MapListener {
            override fun onScroll(event: ScrollEvent?) = false
            override fun onZoom(event: ZoomEvent?): Boolean {
                event?.let { zoomStep = zoomStepOf(it.zoomLevel) }
                return false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.addMapListener(listener)
        onDispose {
            saveCamera()
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.removeMapListener(listener)
            mapView.onDetach()
        }
    }

    LaunchedEffect(moveTo) {
        if (moveTo != null) {
            mapView.controller.animateTo(moveTo.center.toOsm(), moveTo.zoom, ANIMATION_MILLIS)
            onMoveHandled()
        }
    }

    LaunchedEffect(places) {
        if (fitted || places.isEmpty()) return@LaunchedEffect
        fitted = true
        val fit = {
            if (places.size == 1) {
                mapView.controller.setZoom(SINGLE_STOP_ZOOM)
                mapView.controller.setCenter(places.single().point.toOsm())
            } else {
                // Arriba se deja más margen: ahí flotan el nombre del itinerario y el aviso de ubicación.
                val box = BoundingBox.fromGeoPoints(places.map { it.point.toOsm() })
                val span = box.latitudeSpan
                val roomy = BoundingBox(box.latNorth + span * 0.45, box.lonEast, box.latSouth - span * 0.15, box.lonWest)
                mapView.zoomToBoundingBox(roomy, false, fitPadding)
            }
        }
        // Encuadrar necesita el tamaño de la vista: si todavía no se midió, se espera al primer layout.
        if (mapView.width > 0 && mapView.height > 0) fit() else mapView.addOnFirstLayoutListener { _, _, _, _, _ -> fit() }
    }

    LaunchedEffect(places, userLocation, selectedId, zoomStep, groupColor, route) {
        mapView.overlays.clear()
        mapView.overlays += MapEventsOverlay(object : MapEventsReceiver {
            // Tocar el mapa vacío cierra la tarjeta del lugar.
            override fun singleTapConfirmedHelper(p: OsmPoint?): Boolean {
                select(null)
                return false
            }

            override fun longPressHelper(p: OsmPoint?) = false
        })
        userLocation?.let { point ->
            mapView.overlays += Marker(mapView).apply {
                position = point.toOsm()
                title = "Tu ubicación"
                icon = markers.user()
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                setInfoWindow(null)
                setOnMarkerClickListener { _, _ -> true }
            }
        }
        if (route && places.size > 1) {
            mapView.overlays += Polyline(mapView).apply {
                setPoints(places.sortedBy { it.order }.map { it.point.toOsm() })
                outlinePaint.color = groupColor
                outlinePaint.strokeWidth = routeWidth
                outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
                setOnClickListener { _, _, _ -> false }
            }
        }
        val (selected, others) = places.partition { it.place.id == selectedId }
        val worldSize = TileSystem.MapSize(zoomStep / 2.0)
        val tiles = MapView.getTileSystem()
        // Las paradas no se agrupan: cada número tiene que verse.
        val groups = if (route) others.map { listOf(it) } else groupNearby(others, groupRadius) { item ->
            tiles.getX01FromLongitude(item.point.longitude) * worldSize to tiles.getY01FromLatitude(item.point.latitude) * worldSize
        }
        groups.forEach { group ->
            val single = group.singleOrNull()
            mapView.overlays += when {
                single == null -> groupMarker(mapView, markers, group, groupColor)
                route -> stopMarker(mapView, markers, single, selected = false) { select(it) }
                else -> placeMarker(mapView, markers, single, selected = false) { select(it) }
            }
        }
        // El elegido va al final para que quede encima de los demás.
        selected.forEach {
            mapView.overlays += if (route) stopMarker(mapView, markers, it, selected = true) { id -> select(id) } else placeMarker(mapView, markers, it, selected = true) { id -> select(id) }
        }
        mapView.invalidate()
    }

    // clipToBounds: osmdroid dibuja teselas fuera de su vista si se acerca antes del primer layout
    // (pasa al abrir centrado desde la ficha) y taparía lo que está alrededor.
    AndroidView(factory = { mapView }, modifier = modifier.clipToBounds())
}

private fun placeMarker(map: MapView, markers: MarkerFactory, item: MapPlace, selected: Boolean, onSelect: (Int) -> Unit) = Marker(map).apply {
    val style = item.place.categoryStyle
    position = item.point.toOsm()
    title = item.place.name
    icon = markers.place(style.icon, style.color.toArgb(), selected)
    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
    setInfoWindow(null)
    setOnMarkerClickListener { _, view ->
        onSelect(item.place.id)
        view.controller.animateTo(position)
        true
    }
}

/** Parada numerada de un recorrido, del color de su categoría. */
private fun stopMarker(map: MapView, markers: MarkerFactory, item: MapPlace, selected: Boolean, onSelect: (Int) -> Unit) = Marker(map).apply {
    position = item.point.toOsm()
    title = "Parada ${item.order} · ${item.place.name}"
    icon = markers.stop(item.order ?: 0, item.place.categoryStyle.color.toArgb(), selected)
    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
    setInfoWindow(null)
    setOnMarkerClickListener { _, view ->
        onSelect(item.place.id)
        view.controller.animateTo(position)
        true
    }
}

/** Al tocar un grupo el mapa se acerca hasta que sus lugares se separen. */
private fun groupMarker(map: MapView, markers: MarkerFactory, group: List<MapPlace>, color: Int) = Marker(map).apply {
    position = OsmPoint(group.map { it.point.latitude }.average(), group.map { it.point.longitude }.average())
    title = "${group.size} lugares"
    icon = markers.group(group.size, color)
    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
    setInfoWindow(null)
    setOnMarkerClickListener { _, view ->
        view.controller.animateTo(position, (view.zoomLevelDouble + 1.5).coerceAtMost(view.maxZoomLevel), ANIMATION_MILLIS)
        true
    }
}

private const val ANIMATION_MILLIS = 500L
private const val SINGLE_STOP_ZOOM = 16.0

private fun zoomStepOf(zoom: Double) = floor(zoom * 2).toInt()

private fun GeoPoint.toOsm() = OsmPoint(latitude, longitude)

private fun MapView.camera() = MapCamera(GeoPoint(mapCenter.latitude, mapCenter.longitude), zoomLevelDouble)

private fun createMapView(context: Context, camera: MapCamera): MapView {
    // La política de OpenStreetMap pide identificar la app; las teselas se guardan en la caché de la app.
    Configuration.getInstance().apply {
        userAgentValue = "ExplorePuno/${BuildConfig.VERSION_NAME} (${context.packageName})"
        osmdroidBasePath = context.cacheDir
        osmdroidTileCache = File(context.cacheDir, "osm-tiles")
    }
    return MapView(context).apply {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        // Se acerca con dos dedos o con doble toque: los botones + y − taparían la tarjeta.
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
        isTilesScaledToDpi = true
        minZoomLevel = 5.0
        maxZoomLevel = 19.0
        controller.setZoom(camera.zoom)
        controller.setCenter(camera.center.toOsm())
        setBackgroundColor(AndroidColor.rgb(0xE6, 0xEE, 0xEC))
        overlayManager.tilesOverlay.loadingBackgroundColor = AndroidColor.rgb(0xE6, 0xEE, 0xEC)
        overlayManager.tilesOverlay.loadingLineColor = AndroidColor.rgb(0xD6, 0xE0, 0xDE)
        contentDescription = "Mapa de Puno con los atractivos y negocios. Usa el botón Lista para una lista accesible."
    }
}
