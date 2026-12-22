package pe.edu.unap.explorepuno.feature.itinerarios

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import pe.edu.unap.explorepuno.R
import pe.edu.unap.explorepuno.core.designsystem.component.InlineError
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.core.designsystem.travel.CategoryLabel
import pe.edu.unap.explorepuno.core.designsystem.travel.PlacePhoto
import pe.edu.unap.explorepuno.core.designsystem.travel.TextileBand
import pe.edu.unap.explorepuno.core.designsystem.travel.TravelIcon
import pe.edu.unap.explorepuno.core.designsystem.travel.TravelMessage
import pe.edu.unap.explorepuno.core.designsystem.travel.TravelTheme
import pe.edu.unap.explorepuno.domain.model.Geo
import pe.edu.unap.explorepuno.domain.model.Trip
import pe.edu.unap.explorepuno.domain.model.geoPointOrNull
import pe.edu.unap.explorepuno.domain.model.TripStop

/** Lo que se puede hacer con las paradas del recorrido. */
class StopActions(
    val onOpen: (Int) -> Unit,
    val onMove: (Int, Int) -> Unit,
    val onVisited: (Int, Boolean) -> Unit,
    val onNote: (Int) -> Unit,
    val onRemove: (Int) -> Unit,
)

/** Detalle de un itinerario (I3, boceto P-09): portada, notas y recorrido como línea de tiempo. */
@Composable
fun TripDetailRoute(
    onDeleted: () -> Unit,
    onOpenPlace: (Int) -> Unit,
    onExplore: () -> Unit,
    onShowOnMap: (Int) -> Unit = {},
    viewModel: TripDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.deleted) { if (uiState.deleted) onDeleted() }
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(uiState.removed) {
        val stop = uiState.removed?.stop ?: return@LaunchedEffect
        val result = snackbar.showSnackbar(
            message = "Quitaste ${stop.place.name}",
            // Un lugar que ya no está publicado no se puede volver a agregar.
            actionLabel = if (stop.published) "Deshacer" else null,
            withDismissAction = true,
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) viewModel.undoRemove() else viewModel.forgetRemoved()
    }
    TravelTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box {
                UiStateContent(state = uiState.trip, onRetry = viewModel::load, loadingMessage = "Abriendo el itinerario…") { trip ->
                    TripDetailContent(
                        trip = trip,
                        today = viewModel.today(),
                        isBusy = uiState.isBusy,
                        actionError = uiState.actionError,
                        onDismissError = viewModel::dismissError,
                        actions = StopActions(onOpenPlace, viewModel::move, viewModel::setVisited, viewModel::openNote, viewModel::remove),
                        onEdit = viewModel::openEdit,
                        onDelete = viewModel::askDelete,
                        onExplore = onExplore,
                        onShowOnMap = { onShowOnMap(trip.id) },
                    )
                }
                SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
        uiState.form?.let { form ->
            TripFormSheet(
                title = "Editar itinerario",
                form = form,
                onNameChange = viewModel::onNameChange,
                onDateChange = viewModel::onDateChange,
                onNotesChange = viewModel::onNotesChange,
                onConfirm = viewModel::saveEdit,
                onDismiss = viewModel::dismissForm,
            )
        }
        uiState.noteForm?.let { form ->
            StopNoteSheet(form = form, onChange = viewModel::onNoteChange, onSave = viewModel::saveNote, onDismiss = viewModel::dismissNote)
        }
        val trip = (uiState.trip as? pe.edu.unap.explorepuno.core.ui.UiState.Success)?.data
        if (uiState.confirmDelete && trip != null) {
            DeleteTripDialog(trip, onConfirm = viewModel::delete, onDismiss = viewModel::dismissDelete)
        }
    }
}

@Composable
fun DeleteTripDialog(trip: Trip, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { TravelIcon(R.drawable.ic_viaje_eliminar, Modifier.size(28.dp), MaterialTheme.colorScheme.error) },
        title = { Text("¿Eliminar «${trip.name}»?") },
        text = {
            val content = when (trip.stops.size) {
                0 -> "Se borrará de tu agenda."
                1 -> "Se borrará de tu agenda con su lugar y su nota."
                else -> "Se borrará de tu agenda con sus ${trip.stops.size} lugares y sus notas."
            }
            Text("$content No se puede deshacer.")
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("itinerario_confirmar_eliminar"),
            ) { Text("Eliminar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Conservar") } },
    )
}

@Composable
fun TripDetailContent(
    trip: Trip,
    today: LocalDate,
    isBusy: Boolean,
    actionError: String?,
    onDismissError: () -> Unit,
    actions: StopActions,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onExplore: () -> Unit,
    onShowOnMap: (() -> Unit)? = null,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("itinerario_detalle"),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item(key = "portada") {
            // La lista de paradas trae fotos aunque la respuesta no traiga portada.
            val cover = trip.coverUrl ?: trip.stops.firstNotNullOfOrNull { it.place.mainImageUrl }
            TripCover(trip.copy(coverUrl = cover), modifier = Modifier.fillMaxWidth().height(if (cover != null) 200.dp else 96.dp))
            TextileBand(modifier = Modifier.fillMaxWidth(), height = 10.dp)
        }
        item(key = "resumen") { TripHeader(trip, today, isBusy, onEdit, onDelete) }
        actionError?.let {
            item(key = "error") { InlineError(message = it, onDismiss = onDismissError, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
        }
        if (trip.stops.isEmpty()) {
            item(key = "vacio") {
                TravelMessage(
                    icon = R.drawable.ic_viaje_mapa,
                    title = "Elige tu primera parada",
                    message = "Toca un lugar del mapa y agrégalo a este itinerario. También puedes hacerlo desde su ficha.",
                    actionLabel = "Ver el mapa",
                    onAction = onExplore,
                )
            }
        } else {
            item(key = "recorrido") { RouteTitle(trip, onShowOnMap) }
            itemsIndexed(trip.stops, key = { _, stop -> stop.id }) { index, stop ->
                TimelineStop(
                    stop = stop,
                    number = index + 1,
                    next = trip.stops.getOrNull(index + 1),
                    enabled = !isBusy,
                    actions = actions,
                    modifier = Modifier.animateItem(),
                )
            }
            item(key = "agregar") {
                OutlinedButton(
                    onClick = onExplore,
                    modifier = Modifier.fillMaxWidth().padding(start = 64.dp, end = 16.dp, top = 12.dp).testTag("itinerario_agregar_lugares"),
                ) {
                    Icon(painterResource(R.drawable.ic_viaje_agregar), contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Agregar lugares", modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun TripHeader(trip: Trip, today: LocalDate, isBusy: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    Column(modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            Text(
                trip.name,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f).padding(top = 6.dp).semantics { heading() },
            )
            OptionsMenu(description = "Opciones del itinerario", enabled = !isBusy, testTag = "itinerario_opciones") { close ->
                MenuItem("Editar", R.drawable.ic_viaje_editar, "itinerario_editar") { close(); onEdit() }
                MenuItem("Eliminar", R.drawable.ic_viaje_eliminar, "itinerario_eliminar") { close(); onDelete() }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TravelIcon(R.drawable.ic_viaje_calendario, Modifier.size(20.dp), MaterialTheme.colorScheme.secondary)
            Text("${trip.date.toSpanishText()} · ${relativeDay(trip.date, today).lowercase()}", modifier = Modifier.padding(end = 12.dp))
        }
        val notes = trip.notes
        if (notes == null) {
            TextButton(onClick = onEdit, enabled = !isBusy, contentPadding = PaddingValues(0.dp)) {
                Icon(painterResource(R.drawable.ic_viaje_nota), contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Agregar notas", modifier = Modifier.padding(start = 8.dp))
            }
        } else {
            Surface(
                onClick = onEdit,
                enabled = !isBusy,
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, end = 12.dp).testTag("itinerario_ver_notas"),
            ) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(painterResource(R.drawable.ic_viaje_nota), contentDescription = "Notas", modifier = Modifier.size(20.dp))
                    Text(notes, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun RouteTitle(trip: Trip, onShowOnMap: (() -> Unit)?) {
    val visited = trip.stops.count { it.visited }
    val total = trip.stops.size
    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("Recorrido", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).semantics { heading() })
            Text(
                if (visited == total) "Completo" else "$visited de $total visitados",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(
            progress = { visited.toFloat() / total },
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            drawStopIndicator = {},
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
        )
        if (onShowOnMap != null) {
            // Solo las paradas publicadas y con coordenadas salen en el mapa.
            val onMap = trip.stops.count { it.published && it.place.geoPointOrNull() != null }
            OutlinedButton(
                onClick = onShowOnMap,
                enabled = onMap > 0,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("itinerario_ver_mapa"),
            ) {
                Icon(painterResource(R.drawable.ic_viaje_ruta), contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    if (onMap > 0) "Ver el recorrido en el mapa" else "Las paradas no tienen ubicación publicada",
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

/** Una parada: el número sobre la línea del recorrido y, a la derecha, la tarjeta del lugar. */
@Composable
private fun TimelineStop(
    stop: TripStop,
    number: Int,
    next: TripStop?,
    enabled: Boolean,
    actions: StopActions,
    modifier: Modifier = Modifier,
) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                // La línea une el centro de este número con el del siguiente; el primero no la trae de arriba.
                val x = 34.dp.toPx()
                val center = 30.dp.toPx()
                val top = if (number == 1) center else 0f
                val bottom = if (next == null) center else size.height
                drawLine(line, Offset(x, top), Offset(x, bottom), strokeWidth = 3.dp.toPx())
            }
            .padding(start = 16.dp, end = 16.dp)
            .testTag("parada_${stop.id}"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StopNode(number = number, visited = stop.visited, modifier = Modifier.padding(top = 12.dp))
        Column(modifier = Modifier.weight(1f)) {
            StopCard(stop = stop, isFirst = number == 1, isLast = next == null, enabled = enabled, actions = actions)
            if (next != null) {
                val meters = distanceBetween(stop, next)
                Text(
                    // Es la distancia en línea recta: la app no calcula rutas por carretera.
                    if (meters != null) "A ${Geo.formatDistance(meters)} en línea recta" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun StopNode(number: Int, visited: Boolean, modifier: Modifier = Modifier) {
    val fill by animateColorAsState(
        if (visited) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
        label = "parada visitada",
    )
    Surface(
        shape = CircleShape,
        color = fill,
        contentColor = if (visited) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
        modifier = modifier.size(36.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (visited) {
                Icon(painterResource(R.drawable.ic_viaje_listo), contentDescription = "Parada $number, visitada", modifier = Modifier.size(20.dp))
            } else {
                Text(number.toString(), style = MaterialTheme.typography.labelLarge, modifier = Modifier.semantics { contentDescription = "Parada $number" })
            }
        }
    }
}

/** Subir y bajar con botones: funciona con TalkBack, a diferencia de arrastrar (RNF-02). */
@Composable
private fun StopCard(stop: TripStop, isFirst: Boolean, isLast: Boolean, enabled: Boolean, actions: StopActions) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Surface(onClick = { actions.onOpen(stop.place.id) }, enabled = stop.published, color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PlacePhoto(stop.place, modifier = Modifier.size(72.dp).clip(MaterialTheme.shapes.small))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    CategoryLabel(stop.place)
                    Text(stop.place.name, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    if (stop.published) {
                        stop.place.district?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        Text("Este lugar ya no está publicado", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
        stop.note?.let { note ->
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TravelIcon(R.drawable.ic_viaje_nota, Modifier.size(18.dp), MaterialTheme.colorScheme.tertiary)
                Text(note, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Row(modifier = Modifier.padding(start = 6.dp, end = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            VisitedToggle(stop, enabled, onChange = { actions.onVisited(stop.id, it) }, modifier = Modifier.weight(1f))
            IconButton(
                onClick = { actions.onMove(stop.id, -1) },
                enabled = enabled && !isFirst,
                modifier = Modifier.testTag("parada_subir_${stop.id}"),
            ) { Icon(painterResource(R.drawable.ic_viaje_subir), contentDescription = "Subir ${stop.place.name}") }
            IconButton(
                onClick = { actions.onMove(stop.id, 1) },
                enabled = enabled && !isLast,
                modifier = Modifier.testTag("parada_bajar_${stop.id}"),
            ) { Icon(painterResource(R.drawable.ic_viaje_bajar), contentDescription = "Bajar ${stop.place.name}") }
            OptionsMenu(description = "Más opciones de ${stop.place.name}", enabled = enabled, testTag = "parada_opciones_${stop.id}") { close ->
                MenuItem(if (stop.note == null) "Agregar nota" else "Editar nota", R.drawable.ic_viaje_nota, "parada_nota_${stop.id}") {
                    close()
                    actions.onNote(stop.id)
                }
                MenuItem("Quitar del itinerario", R.drawable.ic_viaje_eliminar, "parada_quitar_${stop.id}") {
                    close()
                    actions.onRemove(stop.id)
                }
            }
        }
    }
}

@Composable
private fun VisitedToggle(stop: TripStop, enabled: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val color = if (stop.visited) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .toggleable(value = stop.visited, enabled = enabled, role = Role.Checkbox, onValueChange = onChange)
            .semantics { stateDescription = if (stop.visited) "Visitado" else "Sin visitar" }
            .testTag("parada_visitada_${stop.id}")
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = if (stop.visited) color else MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(2.dp, color),
            modifier = Modifier.size(22.dp),
        ) {
            if (stop.visited) TravelIcon(R.drawable.ic_viaje_listo, Modifier.padding(3.dp), MaterialTheme.colorScheme.onPrimary)
        }
        Text("Visitado", style = MaterialTheme.typography.labelLarge, color = color)
    }
}

@Composable
private fun OptionsMenu(description: String, enabled: Boolean, testTag: String, items: @Composable (close: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, enabled = enabled, modifier = Modifier.testTag(testTag)) {
            Icon(painterResource(R.drawable.ic_viaje_mas), contentDescription = description)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) { items { open = false } }
    }
}

@Composable
private fun MenuItem(label: String, icon: Int, testTag: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = { Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp)) },
        onClick = onClick,
        modifier = Modifier.testTag(testTag),
    )
}
