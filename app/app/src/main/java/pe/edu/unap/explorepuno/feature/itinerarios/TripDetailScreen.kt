package pe.edu.unap.explorepuno.feature.itinerarios

import androidx.compose.runtime.getValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.core.designsystem.component.EmptyState
import pe.edu.unap.explorepuno.core.designsystem.component.InlineError
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.domain.model.Trip
import pe.edu.unap.explorepuno.domain.model.TripStop
@Composable
fun TripDetailRoute(onDeleted: () -> Unit, onOpenPlace: (Int) -> Unit, viewModel: TripDetailViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.deleted) { if (uiState.deleted) onDeleted() }
    UiStateContent(state = uiState.trip, onRetry = viewModel::load, loadingMessage = "Abriendo el itinerario…") { trip ->
        TripDetailContent(
            trip = trip,
            isBusy = uiState.isBusy,
            actionError = uiState.actionError,
            onDismissError = viewModel::dismissError,
            onMove = viewModel::move,
            onVisited = viewModel::setVisited,
            onRemove = viewModel::remove,
            onEdit = viewModel::openEdit,
            onDelete = viewModel::askDelete,
            onOpenPlace = onOpenPlace,
        )
    }
    uiState.form?.let { form ->
        TripFormDialog(
            title = "Editar itinerario",
            form = form,
            onNameChange = viewModel::onNameChange,
            onDateChange = viewModel::onDateChange,
            onConfirm = viewModel::saveEdit,
            onDismiss = viewModel::dismissForm,
        )
    }
    if (uiState.confirmDelete) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDelete,
            title = { Text("¿Eliminar este itinerario?") },
            text = { Text("Se borrará con todas sus paradas. No se puede deshacer.") },
            confirmButton = { Button(onClick = viewModel::delete, modifier = Modifier.testTag("itinerario_confirmar_eliminar")) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = viewModel::dismissDelete) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun TripDetailContent(
    trip: Trip,
    isBusy: Boolean,
    actionError: String?,
    onDismissError: () -> Unit,
    onMove: (Int, Int) -> Unit,
    onVisited: (Int, Boolean) -> Unit,
    onRemove: (Int) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenPlace: (Int) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("itinerario_detalle"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(trip.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(trip.date.toSpanishText(), color = MaterialTheme.colorScheme.primary)
            trip.notes?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                OutlinedButton(onClick = onEdit, enabled = !isBusy) { Text("Editar") }
                OutlinedButton(onClick = onDelete, enabled = !isBusy, modifier = Modifier.testTag("itinerario_eliminar")) { Text("Eliminar") }
            }
        }
        actionError?.let { item { InlineError(message = it, onDismiss = onDismissError) } }
        if (trip.stops.isEmpty()) {
            item {
                EmptyState(
                    title = "Sin lugares todavía",
                    message = "Abre la ficha de un lugar en Explorar o en el Mapa y toca «Agregar a itinerario».",
                )
            }
        } else {
            item {
                val visited = trip.stops.count { it.visited }
                Text("Paradas ($visited de ${trip.stops.size} visitadas)", style = MaterialTheme.typography.titleMedium)
            }
            items(trip.stops, key = { it.id }) { stop ->
                StopCard(
                    stop = stop,
                    isFirst = stop == trip.stops.first(),
                    isLast = stop == trip.stops.last(),
                    enabled = !isBusy,
                    onMove = { offset -> onMove(stop.id, offset) },
                    onVisited = { onVisited(stop.id, it) },
                    onRemove = { onRemove(stop.id) },
                    onOpen = { onOpenPlace(stop.place.id) },
                )
            }
        }
    }
}

/** Subir y bajar con botones: funciona con TalkBack, a diferencia de arrastrar (RNF-02). */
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
    Card(modifier = Modifier.fillMaxWidth().testTag("parada_${stop.id}")) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${stop.order}.", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(end = 8.dp))
                Column(modifier = Modifier.weight(1f).clickable(onClickLabel = "Abrir ficha", onClick = onOpen)) {
                    Text(stop.place.name, fontWeight = FontWeight.Bold)
                    Text(
                        listOfNotNull(stop.place.category?.name, stop.place.district).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (!stop.published) {
                        Text("Este lugar ya no está publicado", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                    stop.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
                Checkbox(
                    checked = stop.visited,
                    onCheckedChange = onVisited,
                    enabled = enabled,
                    modifier = Modifier.semantics { stateDescription = if (stop.visited) "Visitado" else "Sin visitar" },
                )
            }
            HorizontalDivider()
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onMove(-1) }, enabled = enabled && !isFirst, modifier = Modifier.testTag("parada_subir_${stop.id}")) {
                    Text("↑ Subir")
                }
                TextButton(onClick = { onMove(1) }, enabled = enabled && !isLast, modifier = Modifier.testTag("parada_bajar_${stop.id}")) {
                    Text("↓ Bajar")
                }
                TextButton(onClick = onRemove, enabled = enabled) { Text("Quitar") }
            }
        }
    }
}
