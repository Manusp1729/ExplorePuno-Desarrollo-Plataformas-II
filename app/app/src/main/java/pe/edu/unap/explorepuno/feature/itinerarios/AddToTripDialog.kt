package pe.edu.unap.explorepuno.feature.itinerarios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.domain.model.Trip
/** Diálogo de la ficha para elegir a qué itinerario agregar el lugar. */
@Composable
fun AddToTripDialog(state: AddToTripUiState, onPick: (Trip) -> Unit, onDismiss: () -> Unit) {
    if (!state.isOpen) return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar a itinerario") },
        text = {
            Column {
                UiStateContent(state = state.trips, onRetry = {}, loadingMessage = "Cargando…") { trips ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        trips.forEach { trip ->
                            OutlinedButton(
                                onClick = { onPick(trip) },
                                enabled = state.sendingTripId == null,
                                modifier = Modifier.fillMaxWidth().testTag("agregar_a_${trip.id}"),
                            ) {
                                Text(if (state.sendingTripId == trip.id) "Agregando…" else "${trip.name} · ${trip.date}")
                            }
                        }
                    }
                }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 6.dp)) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}
