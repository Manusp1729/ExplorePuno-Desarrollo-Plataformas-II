package pe.edu.unap.explorepuno.feature.itinerarios

import androidx.compose.runtime.setValue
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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import pe.edu.unap.explorepuno.core.designsystem.component.EmptyState
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.core.designsystem.component.FormTextField
private val DATE_FORMAT = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-PE"))

fun LocalDate.toSpanishText(): String = format(DATE_FORMAT).replaceFirstChar { it.uppercase() }

/** Pestaña Itinerarios (I3, boceto P-04): agenda por fecha. */
@Composable
fun TripsRoute(
    onOpenTrip: (Int) -> Unit,
    onOpenLogin: () -> Unit,
    viewModel: TripsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    if (!uiState.isSignedIn) {
        EmptyState(
            title = "Inicia sesión para tus itinerarios",
            message = "Tus itinerarios se guardan en tu cuenta y los ves en cualquier teléfono.",
            actionLabel = "Iniciar sesión",
            onAction = onOpenLogin,
        )
        return
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Agenda", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Button(onClick = viewModel::openCreate, modifier = Modifier.testTag("itinerario_nuevo")) { Text("Nuevo itinerario") }
        }
        UiStateContent(
            state = uiState.trips,
            onRetry = viewModel::load,
            loadingMessage = "Cargando tus itinerarios…",
            emptyActionLabel = "Crear itinerario",
            onEmptyAction = viewModel::openCreate,
        ) { trips ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("itinerarios_lista"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(trips, key = { it.id }) { trip ->
                    val past = trip.date.isBefore(viewModel.today())
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("itinerario_${trip.id}")
                            .clickable(onClickLabel = "Abrir itinerario") { onOpenTrip(trip.id) },
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(trip.date.toSpanishText(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(trip.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                (if (trip.stopCount == 1) "1 lugar" else "${trip.stopCount} lugares") + if (past) " · ya pasó" else "",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
    uiState.form?.let { form ->
        TripFormDialog(
            title = "Nuevo itinerario",
            form = form,
            onNameChange = viewModel::onNameChange,
            onDateChange = viewModel::onDateChange,
            onConfirm = { viewModel.create(onOpenTrip) },
            onDismiss = viewModel::dismissForm,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripFormDialog(
    title: String,
    form: TripForm,
    onNameChange: (String) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!form.isSending) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FormTextField(
                    value = form.name,
                    onValueChange = onNameChange,
                    label = "Nombre",
                    error = form.nameError,
                    testTag = "itinerario_nombre",
                    enabled = !form.isSending,
                )
                Text("Fecha de la visita", style = MaterialTheme.typography.labelMedium)
                OutlinedButton(onClick = { pickingDate = true }, enabled = !form.isSending, modifier = Modifier.testTag("itinerario_fecha")) {
                    Text(form.date.toSpanishText())
                }
                form.dateError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                form.error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, enabled = !form.isSending, modifier = Modifier.testTag("itinerario_guardar")) {
                Text(if (form.isSending) "Guardando…" else "Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !form.isSending) { Text("Cancelar") } },
    )
    if (pickingDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = form.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onDateChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    pickingDate = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { pickingDate = false }) { Text("Cancelar") } },
        ) { DatePicker(state = state) }
    }
}
