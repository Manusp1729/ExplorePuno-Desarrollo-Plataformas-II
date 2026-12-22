package pe.edu.unap.explorepuno.feature.trips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.R
import pe.edu.unap.explorepuno.core.designsystem.travel.PlacePhoto
import pe.edu.unap.explorepuno.core.designsystem.travel.TravelIcon
import pe.edu.unap.explorepuno.core.designsystem.travel.TravelTheme
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.CatalogPlace
import pe.edu.unap.explorepuno.domain.model.Trip

/** Hoja "Agregar a itinerario" (P-10). La abren la ficha del lugar y la tarjeta del mapa. */
@Composable
fun AddToTripSheet(viewModel: AddToTripViewModel, place: CatalogPlace, onOpenLogin: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (!state.isOpen) return
    TravelTheme {
        TravelSheet(isSending = state.sendingTripId != null || state.form?.isSending == true, onDismiss = viewModel::dismiss) {
            AddToTripContent(
                state = state,
                place = place,
                onPick = { viewModel.add(it, place.id) },
                onRetry = viewModel::load,
                onOpenCreate = viewModel::openCreate,
                onLogin = {
                    viewModel.dismiss()
                    onOpenLogin()
                },
            ) { form ->
                TripFormFields("Nuevo itinerario", form, viewModel::onNameChange, viewModel::onDateChange, viewModel::onNotesChange)
                SheetActions(
                    isSending = form.isSending,
                    confirmLabel = "Crear y agregar",
                    onConfirm = { viewModel.createAndAdd(place.id) },
                    onCancel = viewModel::dismissCreate,
                    cancelLabel = "Volver",
                )
            }
        }
    }
}

@Composable
fun AddToTripContent(
    state: AddToTripUiState,
    place: CatalogPlace,
    onPick: (Trip) -> Unit,
    onRetry: () -> Unit,
    onOpenCreate: () -> Unit,
    onLogin: () -> Unit,
    createForm: @Composable (TripForm) -> Unit,
) {
    PlaceHeader(place)
    state.form?.let {
        createForm(it)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (state.needsLogin) {
            Text("Inicia sesión para guardar este lugar en un itinerario. Tus itinerarios quedan en tu cuenta.")
            Button(onClick = onLogin, modifier = Modifier.fillMaxWidth()) { Text("Iniciar sesión") }
            return@Column
        }
        when (val trips = state.trips) {
            UiState.Loading -> Row(
                modifier = Modifier.padding(vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                Text("Cargando tus itinerarios…")
            }
            is UiState.Error -> {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TravelIcon(R.drawable.ic_viaje_sin_conexion, Modifier.size(24.dp), MaterialTheme.colorScheme.error)
                    SheetError(trips.message)
                }
                OutlinedButton(onClick = onRetry, modifier = Modifier.testTag("agregar_reintentar")) { Text("Reintentar") }
            }
            is UiState.Empty -> {
                Text(trips.title, style = MaterialTheme.typography.titleMedium)
                Text(trips.message, color = MaterialTheme.colorScheme.onSurfaceVariant)
                CreateButton(onOpenCreate, enabled = true)
            }
            is UiState.Success -> {
                trips.data.forEach { trip ->
                    TripOption(trip, isSending = state.sendingTripId == trip.id, enabled = state.sendingTripId == null, onClick = { onPick(trip) })
                }
                state.error?.let { SheetError(it) }
                CreateButton(onOpenCreate, enabled = state.sendingTripId == null)
            }
        }
    }
}

@Composable
private fun PlaceHeader(place: CatalogPlace) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlacePhoto(place, modifier = Modifier.size(64.dp).clip(MaterialTheme.shapes.small), iconSize = 28.dp)
        Column {
            Text("Agregar a un itinerario", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(place.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        }
    }
}

@Composable
private fun TripOption(trip: Trip, isSending: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().testTag("agregar_a_${trip.id}"),
    ) {
        Row(
            modifier = Modifier.heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(trip.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${trip.date.toShortSpanishText()} · ${stopsSummary(trip)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isSending) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                TravelIcon(R.drawable.ic_viaje_agregar, Modifier.size(24.dp), MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun CreateButton(onClick: () -> Unit, enabled: Boolean) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().testTag("agregar_crear")) {
        Icon(painterResource(R.drawable.ic_viaje_agenda), contentDescription = null, modifier = Modifier.size(18.dp))
        Text("Crear uno nuevo", modifier = Modifier.padding(start = 8.dp))
    }
}
