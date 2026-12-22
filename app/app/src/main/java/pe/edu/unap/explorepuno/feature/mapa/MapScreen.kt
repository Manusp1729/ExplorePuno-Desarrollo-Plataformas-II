package pe.edu.unap.explorepuno.feature.mapa

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.R
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.core.designsystem.travel.CategoryLabel
import pe.edu.unap.explorepuno.core.designsystem.travel.PlacePhoto
import pe.edu.unap.explorepuno.core.designsystem.travel.TravelIcon
import pe.edu.unap.explorepuno.core.designsystem.travel.TravelTheme
import pe.edu.unap.explorepuno.domain.model.CatalogPlace
import pe.edu.unap.explorepuno.domain.model.Geo
import pe.edu.unap.explorepuno.domain.model.PlaceType
import pe.edu.unap.explorepuno.core.designsystem.component.DemoLabel
import pe.edu.unap.explorepuno.core.designsystem.component.ratingDescription
import pe.edu.unap.explorepuno.core.designsystem.component.ratingText
import pe.edu.unap.explorepuno.feature.itinerarios.AddToTripSheet
import pe.edu.unap.explorepuno.feature.itinerarios.AddToTripViewModel

private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

private const val OSM_COPYRIGHT_URL = "https://www.openstreetmap.org/copyright"

/**
 * Mapa y lista de lugares (I3, boceto P-07), con la ubicación solo si se da permiso. Es la pestaña Mapa
 * y también «Ver ubicación» de la ficha, que abre centrada en ese lugar.
 */
@Composable
fun MapRoute(
    onOpenPlace: (Int) -> Unit,
    onOpenLogin: () -> Unit,
    viewModel: MapViewModel = hiltViewModel(),
    addToTrip: AddToTripViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tripState by addToTrip.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    // El permiso se pide en contexto: cuando la persona toca "Usar mi ubicación", no al abrir la app.
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        // Tras una negativa, Android dice si todavía tiene sentido volver a preguntar.
        val canAskAgain = activity != null && LOCATION_PERMISSIONS.any { ActivityCompat.shouldShowRequestPermissionRationale(activity, it) }
        viewModel.onPermissionResult(granted = result.values.any { it }, canAskAgain = canAskAgain)
    }
    LifecycleResumeEffect(Unit) {
        viewModel.onReturnFromSettings()
        onPauseOrDispose { }
    }
    TravelTheme {
        MapScreen(
            uiState = uiState,
            onLocationAction = {
                when (uiState.locationStatus) {
                    LocationStatus.NOT_REQUESTED, LocationStatus.PERMISSION_DENIED -> permissionLauncher.launch(LOCATION_PERMISSIONS)
                    LocationStatus.PERMISSION_BLOCKED -> context.open(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                    )
                    LocationStatus.DISABLED -> context.open(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    LocationStatus.LOCATING, LocationStatus.FOUND, LocationStatus.NO_SIGNAL -> viewModel.locate()
                }
            },
            onDismissNotice = viewModel::dismissNotice,
            onRetry = viewModel::load,
            onTypeSelected = viewModel::onTypeSelected,
            onToggleList = viewModel::toggleList,
            onSelect = viewModel::select,
            onOpenPlace = onOpenPlace,
            onAddToTrip = addToTrip::open,
            onOpenCopyright = { context.open(Intent(Intent.ACTION_VIEW, OSM_COPYRIGHT_URL.toUri())) },
            message = tripState.message,
            onMessageShown = addToTrip::clearMessage,
        ) { mapModifier ->
            OsmMap(
                places = uiState.visiblePlaces,
                userLocation = uiState.userLocation,
                selectedId = uiState.selectedId,
                initialCamera = viewModel.camera,
                moveTo = uiState.moveTo,
                onMoveHandled = viewModel::onMoveHandled,
                onCameraChanged = viewModel::onCameraChanged,
                onSelect = viewModel::select,
                modifier = mapModifier,
                route = uiState.isTripRoute,
                fitToPlaces = viewModel.shouldFitRoute,
            )
        }
    }
    uiState.selected?.let { AddToTripSheet(viewModel = addToTrip, place = it.place, onOpenLogin = onOpenLogin) }
}

private fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Un emulador sin navegador o sin esa pantalla de Ajustes: no se cierra la app.
    }
}

/** El mapa llega como [map] para que la pantalla no dependa de osmdroid. */
@Composable
fun MapScreen(
    uiState: MapUiState,
    onLocationAction: () -> Unit,
    onDismissNotice: () -> Unit,
    onRetry: () -> Unit,
    onTypeSelected: (PlaceType?) -> Unit,
    onToggleList: () -> Unit,
    onSelect: (Int?) -> Unit,
    onOpenPlace: (Int) -> Unit,
    onAddToTrip: () -> Unit,
    onOpenCopyright: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    onMessageShown: () -> Unit = {},
    map: @Composable (Modifier) -> Unit,
) {
    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        UiStateContent(
            state = uiState.places,
            onRetry = onRetry,
            loadingMessage = "Cargando el mapa…",
            modifier = Modifier.padding(top = 72.dp),
        ) {
            if (!uiState.showList) map(Modifier.fillMaxSize().testTag("mapa_osm"))
        }
        val ready = uiState.places is pe.edu.unap.explorepuno.core.ui.UiState.Success
        Column(modifier = Modifier.fillMaxSize()) {
            // En el recorrido de un itinerario se muestran solo sus paradas: los filtros no tienen sentido.
            if (uiState.isTripRoute) RouteHeader(uiState) else TypeFilters(selected = uiState.typeFilter, onSelected = onTypeSelected)
            if (uiState.focusNotFound) FocusNotFoundNotice()
            LocationNotice(uiState = uiState, onAction = onLocationAction, onDismiss = onDismissNotice)
            if (ready && uiState.showList) PlaceList(places = uiState.visiblePlaces, onOpenPlace = onOpenPlace)
        }
        if (ready) {
            Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp)) {
                if (message != null) SavedMessage(message, onMessageShown)
                MapControls(
                    showList = uiState.showList,
                    status = uiState.locationStatus,
                    onToggleList = onToggleList,
                    onLocationAction = onLocationAction,
                    onOpenCopyright = onOpenCopyright,
                )
                SelectedPlace(
                    selected = uiState.selected.takeUnless { uiState.showList },
                    focusId = uiState.focusId,
                    onOpenPlace = onOpenPlace,
                    onAddToTrip = onAddToTrip,
                    onClose = { onSelect(null) },
                )
            }
        }
    }
}

/** Nombre del itinerario y cuántas paradas se ven, en lugar de los filtros. */
@Composable
private fun RouteHeader(uiState: MapUiState) {
    val shown = (uiState.places as? pe.edu.unap.explorepuno.core.ui.UiState.Success)?.data?.size ?: 0
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).testTag("mapa_recorrido"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_viaje_ruta), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                Text(
                    uiState.tripName ?: "Itinerario",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                val stops = if (shown == 1) "1 parada" else "$shown paradas"
                val offMap = when (uiState.stopsOffMap) {
                    0 -> ""
                    1 -> " · 1 sin ubicación"
                    else -> " · ${uiState.stopsOffMap} sin ubicación"
                }
                Text(
                    "$stops en orden de visita$offMap",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TypeFilters(selected: PlaceType?, onSelected: (PlaceType?) -> Unit) {
    val options = listOf(
        Triple(null, "Todos", R.drawable.ic_viaje_lugar),
        Triple(PlaceType.ATRACTIVO, "Atractivos", R.drawable.ic_viaje_mirador),
        Triple(PlaceType.NEGOCIO, "Negocios", R.drawable.ic_viaje_restaurante),
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(options, key = { it.second }) { (type, label, icon) ->
            val isSelected = selected == type
            FilterChip(
                selected = isSelected,
                onClick = { onSelected(type) },
                label = { Text(label) },
                leadingIcon = { Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp)) },
                shape = CircleShape,
                border = null,
                elevation = FilterChipDefaults.filterChipElevation(elevation = 2.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    iconColor = MaterialTheme.colorScheme.primary,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

private data class NoticeText(@param:DrawableRes val icon: Int, val message: String, val action: String?)

/** Qué decir en cada estado de la ubicación (CA-03). Con la posición lista no hace falta un aviso. */
private fun noticeFor(uiState: MapUiState): NoticeText? = when (uiState.locationStatus) {
    LocationStatus.NOT_REQUESTED -> NoticeText(
        R.drawable.ic_viaje_buscar_ubicacion,
        "Activa tu ubicación para ver qué tan lejos está cada lugar. No sale de tu teléfono.",
        "Usar mi ubicación",
    )
    LocationStatus.LOCATING -> NoticeText(R.drawable.ic_viaje_buscar_ubicacion, "Buscando tu ubicación…", null)
    LocationStatus.FOUND -> uiState.farFromPunoMeters?.let {
        NoticeText(R.drawable.ic_viaje_mi_ubicacion, "Estás a ${Geo.formatDistance(it)} de Puno, por eso el mapa se queda en la ciudad.", null)
    }
    LocationStatus.PERMISSION_DENIED -> NoticeText(
        R.drawable.ic_viaje_sin_ubicacion,
        "Sin permiso de ubicación. El mapa funciona igual, pero sin distancias.",
        "Dar permiso",
    )
    LocationStatus.PERMISSION_BLOCKED -> NoticeText(
        R.drawable.ic_viaje_sin_ubicacion,
        "El permiso de ubicación está bloqueado. Puedes activarlo en Ajustes, en Permisos. El mapa funciona igual, pero sin distancias.",
        "Abrir Ajustes",
    )
    LocationStatus.DISABLED -> NoticeText(
        R.drawable.ic_viaje_sin_ubicacion,
        "La ubicación del teléfono está apagada.",
        "Encender ubicación",
    )
    LocationStatus.NO_SIGNAL -> NoticeText(
        R.drawable.ic_viaje_buscar_ubicacion,
        "No llegó señal de ubicación. Prueba al aire libre.",
        "Reintentar",
    )
}

@Composable
private fun LocationNotice(uiState: MapUiState, onAction: () -> Unit, onDismiss: () -> Unit) {
    val notice = noticeFor(uiState)?.takeUnless { uiState.noticeDismissed } ?: return
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag("mapa_estado_ubicacion"),
    ) {
        Row(modifier = Modifier.padding(start = 14.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (uiState.locationStatus == LocationStatus.LOCATING) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                TravelIcon(notice.icon, Modifier.size(22.dp), MaterialTheme.colorScheme.primary)
            }
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp, top = 8.dp, bottom = if (notice.action == null) 8.dp else 0.dp)) {
                Text(notice.message, style = MaterialTheme.typography.bodyMedium)
                if (notice.action != null) {
                    TextButton(
                        onClick = onAction,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.testTag("mapa_usar_ubicacion"),
                    ) { Text(notice.action) }
                }
            }
            IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.Top)) {
                Icon(painterResource(R.drawable.ic_viaje_cerrar), contentDescription = "Cerrar aviso", modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** La ficha pidió un lugar que no está en el mapa. */
@Composable
private fun FocusNotFoundNotice() {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            "Este lugar todavía no tiene una ubicación publicada en el mapa.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(14.dp),
        )
    }
}

/** Botones flotantes: cambiar entre mapa y lista (al centro) y mi ubicación (a la derecha). */
@Composable
private fun MapControls(
    showList: Boolean,
    status: LocationStatus,
    onToggleList: () -> Unit,
    onLocationAction: () -> Unit,
    onOpenCopyright: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        if (!showList) {
            // Crédito obligatorio de los datos y las teselas de OpenStreetMap.
            Surface(
                onClick = onOpenCopyright,
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
                modifier = Modifier.align(Alignment.BottomStart).testTag("mapa_credito"),
            ) {
                Text(
                    "© OpenStreetMap",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                        .semantics { contentDescription = "Mapa de los colaboradores de OpenStreetMap. Abrir la página de derechos de autor" },
                )
            }
        }
        Surface(
            onClick = onToggleList,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 4.dp,
            modifier = Modifier.align(Alignment.Center).testTag("mapa_alternar_lista"),
        ) {
            Row(
                modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painterResource(if (showList) R.drawable.ic_viaje_mapa else R.drawable.ic_viaje_lista),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Text(if (showList) "Mapa" else "Lista", style = MaterialTheme.typography.labelLarge)
            }
        }
        if (!showList) {
            LocationButton(status = status, onClick = onLocationAction, modifier = Modifier.align(Alignment.CenterEnd))
        }
    }
}

@Composable
private fun LocationButton(status: LocationStatus, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val (icon, description) = when (status) {
        LocationStatus.FOUND -> R.drawable.ic_viaje_mi_ubicacion to "Ir a mi ubicación"
        LocationStatus.LOCATING -> R.drawable.ic_viaje_buscar_ubicacion to "Buscando tu ubicación"
        LocationStatus.NOT_REQUESTED, LocationStatus.NO_SIGNAL -> R.drawable.ic_viaje_buscar_ubicacion to "Usar mi ubicación"
        LocationStatus.PERMISSION_DENIED -> R.drawable.ic_viaje_sin_ubicacion to "Dar permiso de ubicación"
        LocationStatus.PERMISSION_BLOCKED -> R.drawable.ic_viaje_sin_ubicacion to "Abrir Ajustes para dar permiso de ubicación"
        LocationStatus.DISABLED -> R.drawable.ic_viaje_sin_ubicacion to "Encender la ubicación del teléfono"
    }
    Surface(
        onClick = onClick,
        enabled = status != LocationStatus.LOCATING,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.primary,
        shadowElevation = 4.dp,
        modifier = modifier.size(52.dp).testTag("mapa_mi_ubicacion"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (status == LocationStatus.LOCATING) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp).semantics { contentDescription = description }, strokeWidth = 2.dp)
            } else {
                Icon(painterResource(icon), contentDescription = description, modifier = Modifier.size(24.dp))
            }
        }
    }
}

/** Tarjeta del punto elegido: sube desde abajo y conserva su contenido mientras se va. */
@Composable
private fun SelectedPlace(
    selected: MapPlace?,
    focusId: Int?,
    onOpenPlace: (Int) -> Unit,
    onAddToTrip: () -> Unit,
    onClose: () -> Unit,
) {
    var last by remember { mutableStateOf(selected) }
    if (selected != null) last = selected
    AnimatedVisibility(
        visible = selected != null,
        enter = fadeIn() + expandVertically() + slideInVertically { it / 3 },
        exit = fadeOut() + shrinkVertically() + slideOutVertically { it / 3 },
    ) {
        last?.let { item ->
            Column {
                Spacer(Modifier.height(10.dp))
                SelectedPlaceCard(
                    item = item,
                    openLabel = if (item.place.id == focusId) "Volver a la ficha" else "Ver ficha",
                    onOpen = { onOpenPlace(item.place.id) },
                    onAdd = onAddToTrip,
                    onClose = onClose,
                )
            }
        }
    }
}

@Composable
private fun SelectedPlaceCard(item: MapPlace, openLabel: String, onOpen: () -> Unit, onAdd: () -> Unit, onClose: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("mapa_seleccion"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            PlacePhoto(item.place, modifier = Modifier.width(116.dp).fillMaxHeight())
            Column(modifier = Modifier.weight(1f).padding(start = 14.dp, bottom = 12.dp)) {
                Row {
                    Column(modifier = Modifier.weight(1f).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CategoryLabel(item.place)
                        Text(
                            item.stopTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(painterResource(R.drawable.ic_viaje_cerrar), contentDescription = "Cerrar", modifier = Modifier.size(20.dp))
                    }
                }
                PlaceFacts(item, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp, end = 12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = onOpen, modifier = Modifier.testTag("mapa_ver_ficha")) { Text(openLabel) }
                    OutlinedIconButton(onClick = onAdd, modifier = Modifier.testTag("mapa_agregar_itinerario")) {
                        Icon(painterResource(R.drawable.ic_viaje_agregar), contentDescription = "Agregar a un itinerario")
                    }
                }
            }
        }
    }
}

/** Distancia (en línea recta, si hay ubicación) y calificación. */
@Composable
private fun PlaceFacts(item: MapPlace, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        item.distanceMeters?.let {
            Text("A ${Geo.formatDistance(it)} en línea recta", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Rating(item.place)
            if (item.place.isDemo) DemoLabel()
        }
    }
}

@Composable
private fun Rating(place: CatalogPlace) {
    Text(
        ratingText(place.rating, place.reviewCount),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.semantics { contentDescription = ratingDescription(place.rating, place.reviewCount) },
    )
}

/** En un recorrido el nombre lleva su número de parada, el mismo que el marcador. */
private val MapPlace.stopTitle: String get() = order?.let { "Parada $it · ${place.name}" } ?: place.name

@Composable
private fun PlaceList(places: List<MapPlace>, onOpenPlace: (Int) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("mapa_lista"),
        // Abajo queda sitio para que el botón "Mapa" no tape el último lugar.
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(places, key = { it.place.id }) { item ->
            Card(
                modifier = Modifier.fillMaxWidth().animateItem(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = "Abrir ficha") { onOpenPlace(item.place.id) }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    PlacePhoto(item.place, modifier = Modifier.size(88.dp).clip(MaterialTheme.shapes.small))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                        CategoryLabel(item.place)
                        Text(item.stopTitle, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        PlaceFacts(item)
                    }
                }
            }
        }
    }
}

/** Confirma que el lugar se agregó a un itinerario y se retira solo. */
@Composable
private fun SavedMessage(message: String, onShown: () -> Unit) {
    LaunchedEffect(message) {
        kotlinx.coroutines.delay(4_000)
        onShown()
    }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            TravelIcon(R.drawable.ic_viaje_listo, Modifier.size(20.dp), MaterialTheme.colorScheme.onPrimaryContainer)
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
