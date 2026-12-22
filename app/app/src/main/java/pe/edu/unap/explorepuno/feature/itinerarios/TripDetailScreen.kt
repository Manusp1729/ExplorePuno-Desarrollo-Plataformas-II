package pe.edu.unap.explorepuno.feature.itinerarios

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import pe.edu.unap.explorepuno.core.designsystem.component.EmptyState
import pe.edu.unap.explorepuno.core.designsystem.component.InlineError
import pe.edu.unap.explorepuno.core.designsystem.component.PlaceArtwork
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.domain.model.Geo
import pe.edu.unap.explorepuno.domain.model.Trip
import pe.edu.unap.explorepuno.domain.model.TripStop
import pe.edu.unap.explorepuno.domain.model.TripSummary
import pe.edu.unap.explorepuno.domain.model.geoPointOrNull
import pe.edu.unap.explorepuno.domain.model.summary

@Composable
fun TripDetailRoute(
    onDeleted: () -> Unit,
    onOpenPlace: (Int) -> Unit,
    onShowOnMap: (Int) -> Unit,
    onExplore: () -> Unit,
    viewModel: TripDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.deleted) { if (uiState.deleted) onDeleted() }
    // Parada que se quiere quitar: se confirma antes, porque luego habría que buscar el lugar otra vez.
    var stopToRemove by rememberSaveable { mutableStateOf<Int?>(null) }
    UiStateContent(state = uiState.trip, onRetry = viewModel::load, loadingMessage = "Abriendo el itinerario…") { trip ->
        TripDetailContent(
            trip = trip,
            today = viewModel.today(),
            isBusy = uiState.isBusy,
            actionError = uiState.actionError,
            onDismissError = viewModel::dismissError,
            onMove = viewModel::move,
            onVisited = viewModel::setVisited,
            onRemove = { stopToRemove = it },
            onEdit = viewModel::openEdit,
            onDelete = viewModel::askDelete,
            onOpenPlace = onOpenPlace,
            onShowOnMap = { onShowOnMap(trip.id) },
            onExplore = onExplore,
        )
        stopToRemove?.let { stopId ->
            val name = trip.stops.firstOrNull { it.id == stopId }?.place?.name ?: "este lugar"
            AlertDialog(
                onDismissRequest = { stopToRemove = null },
                title = { Text("¿Quitar $name?") },
                text = { Text("Se quitará de «${trip.name}». El lugar sigue en el catálogo y puedes volver a agregarlo.") },
                confirmButton = {
                    Button(onClick = { viewModel.remove(stopId); stopToRemove = null }, modifier = Modifier.testTag("parada_confirmar_quitar")) { Text("Quitar") }
                },
                dismissButton = { TextButton(onClick = { stopToRemove = null }) { Text("Cancelar") } },
            )
        }
    }
    uiState.form?.let { form ->
        TripFormDialog(
            title = "Editar itinerario",
            form = form,
            onNameChange = viewModel::onNameChange,
            onDateChange = viewModel::onDateChange,
            onNotesChange = viewModel::onNotesChange,
            onConfirm = viewModel::saveEdit,
            onDismiss = viewModel::dismissForm,
        )
    }
    if (uiState.confirmDelete) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDelete,
            title = { Text("¿Eliminar este itinerario?") },
            text = { Text("Se borrará con todas sus paradas. No se puede deshacer.") },
            confirmButton = {
                Button(
                    onClick = viewModel::delete,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("itinerario_confirmar_eliminar"),
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissDelete) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun TripDetailContent(
    trip: Trip,
    today: java.time.LocalDate,
    isBusy: Boolean,
    actionError: String?,
    onDismissError: () -> Unit,
    onMove: (Int, Int) -> Unit,
    onVisited: (Int, Boolean) -> Unit,
    onRemove: (Int) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenPlace: (Int) -> Unit,
    onShowOnMap: () -> Unit,
    onExplore: () -> Unit,
) {
    val summary = trip.summary()
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("itinerario_detalle"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item(key = "resumen") {
            TripHeader(
                trip = trip,
                summary = summary,
                today = today,
                isBusy = isBusy,
                canShowMap = trip.stops.any { it.place.geoPointOrNull() != null },
                onEdit = onEdit,
                onDelete = onDelete,
                onShowOnMap = onShowOnMap,
            )
        }
        actionError?.let { item(key = "error") { InlineError(message = it, onDismiss = onDismissError, modifier = Modifier.padding(top = 10.dp)) } }
        if (trip.stops.isEmpty()) {
            item(key = "vacio") {
                EmptyState(
                    title = "Tu día todavía está en blanco",
                    message = "Busca atractivos o negocios en Explorar, abre su ficha y toca «Agregar a itinerario». Aparecerán aquí en orden.",
                    actionLabel = "Buscar lugares",
                    onAction = onExplore,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        } else {
            item(key = "titulo_paradas") {
                Row(modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Recorrido",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    TextButton(onClick = onExplore, enabled = !isBusy, modifier = Modifier.testTag("itinerario_agregar_lugares")) { Text("+ Agregar lugares") }
                }
            }
            itemsIndexed(trip.stops, key = { _, stop -> stop.id }) { index, stop ->
                StopTimelineItem(
                    stop = stop,
                    isFirst = index == 0,
                    isLast = index == trip.stops.lastIndex,
                    metersToNext = summary.legsMeters.getOrNull(index),
                    enabled = !isBusy,
                    onMove = { offset -> onMove(stop.id, offset) },
                    onVisited = { onVisited(stop.id, it) },
                    onRemove = { onRemove(stop.id) },
                    onOpen = { onOpenPlace(stop.place.id) },
                )
            }
            item(key = "pie") {
                Text(
                    "Las distancias son en línea recta entre las coordenadas de cada lugar; el camino real puede ser más largo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

/** Resumen del día: fecha, paradas, destinos, avance y las acciones del itinerario. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TripHeader(
    trip: Trip,
    summary: TripSummary,
    today: java.time.LocalDate,
    isBusy: Boolean,
    canShowMap: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShowOnMap: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().testTag("itinerario_resumen"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DateBadge(trip.date, dimmed = trip.date.isBefore(today))
                Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(trip.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                    Text("${trip.date.toSpanishText()} · ${trip.date.relativeTo(today)}", style = MaterialTheme.typography.bodyMedium)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoPill(stopCountText(trip.stops.size))
                if (summary.districts.isNotEmpty()) InfoPill("Destino: ${summary.districts.joinToString(", ")}")
                summary.straightLineMeters?.let { InfoPill("${Geo.formatDistance(it)} en línea recta") }
            }
            if (trip.stops.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${summary.visitedCount} de ${trip.stops.size} visitadas", style = MaterialTheme.typography.labelLarge)
                    LinearProgressIndicator(
                        progress = { summary.visitedCount.toFloat() / trip.stops.size },
                        trackColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
                    )
                }
            }
            trip.notes?.let { notes ->
                Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Notas", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(onClick = onShowOnMap, enabled = canShowMap && !isBusy, modifier = Modifier.testTag("itinerario_ver_mapa")) { Text("Ver en el mapa") }
                OutlinedButton(onClick = onEdit, enabled = !isBusy, modifier = Modifier.testTag("itinerario_editar")) { Text("Editar") }
                TextButton(
                    onClick = onDelete,
                    enabled = !isBusy,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("itinerario_eliminar"),
                ) { Text("Eliminar") }
            }
        }
    }
}

@Composable
private fun InfoPill(text: String) {
    Surface(color = MaterialTheme.colorScheme.surface, shape = CircleShape) {
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
    }
}

/**
 * Una parada en la línea del recorrido: número (o ✓ si ya se visitó) unido a la siguiente por una línea,
 * y la tarjeta con foto, nombre y categoría. Subir y bajar con botones: funciona con TalkBack, a diferencia
 * de arrastrar (RNF-02).
 */
@Composable
private fun StopTimelineItem(
    stop: TripStop,
    isFirst: Boolean,
    isLast: Boolean,
    metersToNext: Double?,
    enabled: Boolean,
    onMove: (Int) -> Unit,
    onVisited: (Boolean) -> Unit,
    onRemove: () -> Unit,
    onOpen: () -> Unit,
) {
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(40.dp).fillMaxHeight()) {
            Box(modifier = Modifier.width(2.dp).height(8.dp).background(if (isFirst) androidx.compose.ui.graphics.Color.Transparent else lineColor))
            Surface(
                shape = CircleShape,
                color = if (stop.visited) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                contentColor = if (stop.visited) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(32.dp).clearAndSetSemantics { },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(if (stop.visited) "✓" else "${stop.order}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                }
            }
            if (!isLast) Box(modifier = Modifier.width(2.dp).weight(1f).background(lineColor))
        }
        Column(modifier = Modifier.weight(1f).padding(start = 8.dp, bottom = if (isLast) 0.dp else 4.dp)) {
            StopCard(stop = stop, isFirst = isFirst, isLast = isLast, enabled = enabled, onMove = onMove, onVisited = onVisited, onRemove = onRemove, onOpen = onOpen)
            if (!isLast) {
                Text(
                    metersToNext?.let { "↓ ${Geo.formatDistance(it)} en línea recta hasta la siguiente" } ?: "↓ Siguiente parada",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun StopCard(
    stop: TripStop,
    isFirst: Boolean,
    isLast: Boolean,
    enabled: Boolean,
    onMove: (Int) -> Unit,
    onVisited: (Boolean) -> Unit,
    onRemove: () -> Unit,
    onOpen: () -> Unit,
) {
    val place = stop.place
    Card(modifier = Modifier.fillMaxWidth().testTag("parada_${stop.id}")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "Abrir ficha de ${place.name}", onClick = onOpen)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Foto del lugar; la ilustración de la categoría queda debajo si no hay foto o no carga.
            Box(modifier = Modifier.size(76.dp).clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.secondaryContainer)) {
                PlaceArtwork(categorySlug = place.category?.slug, modifier = Modifier.fillMaxSize())
                place.mainImageUrl?.let { url ->
                    AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Parada ${stop.order}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(place.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(place.category?.name, place.district).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!stop.published) {
                    Text("Este lugar ya no está publicado", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
                stop.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }
        HorizontalDivider()
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).semantics(mergeDescendants = true) { stateDescription = if (stop.visited) "Visitado" else "Sin visitar" },
            ) {
                Checkbox(checked = stop.visited, onCheckedChange = onVisited, enabled = enabled, modifier = Modifier.testTag("parada_visitado_${stop.id}"))
                Text("Visitado", style = MaterialTheme.typography.labelLarge)
            }
            TextButton(
                onClick = { onMove(-1) },
                enabled = enabled && !isFirst,
                modifier = Modifier.testTag("parada_subir_${stop.id}").semantics { contentDescription = "Subir parada" },
            ) { Text("↑", style = MaterialTheme.typography.titleMedium) }
            TextButton(
                onClick = { onMove(1) },
                enabled = enabled && !isLast,
                modifier = Modifier.testTag("parada_bajar_${stop.id}").semantics { contentDescription = "Bajar parada" },
            ) { Text("↓", style = MaterialTheme.typography.titleMedium) }
            TextButton(
                onClick = onRemove,
                enabled = enabled,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("parada_quitar_${stop.id}"),
            ) { Text("Quitar") }
        }
    }
}
