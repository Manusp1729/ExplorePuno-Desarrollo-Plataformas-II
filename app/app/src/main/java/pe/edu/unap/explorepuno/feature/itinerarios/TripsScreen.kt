package pe.edu.unap.explorepuno.feature.itinerarios

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import pe.edu.unap.explorepuno.core.designsystem.component.EmptyState
import pe.edu.unap.explorepuno.core.designsystem.component.FormTextField
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.domain.model.Trip

private val SPANISH = Locale.forLanguageTag("es-PE")
private val DATE_FORMAT = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", SPANISH)
private val MONTH_SHORT = DateTimeFormatter.ofPattern("MMM", SPANISH)
private val WEEKDAY_SHORT = DateTimeFormatter.ofPattern("EEE", SPANISH)

fun LocalDate.toSpanishText(): String = format(DATE_FORMAT).replaceFirstChar { it.uppercase() }

/** «Hoy», «Mañana», «En 5 días», «Hace 3 días»: cuánto falta para la visita. */
fun LocalDate.relativeTo(today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(today, this)
    return when {
        days == 0L -> "Hoy"
        days == 1L -> "Mañana"
        days == -1L -> "Ayer"
        days > 1 -> "En $days días"
        else -> "Hace ${-days} días"
    }
}

fun stopCountText(count: Int): String = if (count == 1) "1 parada" else "$count paradas"

/** Pestaña Itinerarios (I3, boceto P-04): agenda por fecha, con los próximos primero. */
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
            title = "Planifica tu visita a Puno",
            message = "Inicia sesión para armar itinerarios por día con los lugares que quieres conocer. Se guardan en tu cuenta.",
            actionLabel = "Iniciar sesión",
            onAction = onOpenLogin,
        )
        return
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Mis itinerarios", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                Text("Organiza tus días en Puno", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = viewModel::openCreate, modifier = Modifier.testTag("itinerario_nuevo")) { Text("+ Nuevo") }
        }
        UiStateContent(
            state = uiState.trips,
            onRetry = viewModel::load,
            loadingMessage = "Cargando tus itinerarios…",
            emptyActionLabel = "Crear mi primer itinerario",
            onEmptyAction = viewModel::openCreate,
        ) { trips ->
            val today = viewModel.today()
            val (upcoming, past) = trips.partition { !it.date.isBefore(today) }
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("itinerarios_lista"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (upcoming.isNotEmpty()) {
                    item(key = "titulo_proximos") { SectionTitle("Próximos") }
                    items(upcoming, key = { it.id }) { trip -> TripCard(trip, today, onClick = { onOpenTrip(trip.id) }) }
                }
                if (past.isNotEmpty()) {
                    item(key = "titulo_pasados") { SectionTitle("Ya realizados") }
                    // Los pasados, del más reciente al más antiguo.
                    items(past.sortedByDescending { it.date }, key = { it.id }) { trip -> TripCard(trip, today, onClick = { onOpenTrip(trip.id) }) }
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
            onNotesChange = viewModel::onNotesChange,
            onConfirm = { viewModel.create(onOpenTrip) },
            onDismiss = viewModel::dismissForm,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 6.dp).semantics { heading() },
    )
}

/** Tarjeta de agenda: la fecha como una hoja de calendario, el nombre y cuántas paradas tiene. */
@Composable
private fun TripCard(trip: Trip, today: LocalDate, onClick: () -> Unit) {
    val past = trip.date.isBefore(today)
    val relative = trip.date.relativeTo(today)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("itinerario_${trip.id}")
            .semantics(mergeDescendants = true) {
                contentDescription = "${trip.name}. ${trip.date.toSpanishText()}, $relative. ${stopCountText(trip.stopCount)}."
            }
            .clickable(onClickLabel = "Abrir itinerario", onClick = onClick),
        colors = if (past) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant) else CardDefaults.cardColors(),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            DateBadge(trip.date, dimmed = past)
            Column(modifier = Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(trip.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "$relative · ${stopCountText(trip.stopCount)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (past) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                )
                trip.notes?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clearAndSetSemantics { })
        }
    }
}

/** Hoja de calendario: día de la semana, número y mes. La lee la tarjeta completa, no por partes. */
@Composable
fun DateBadge(date: LocalDate, dimmed: Boolean = false, modifier: Modifier = Modifier) {
    Surface(
        color = if (dimmed) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer,
        contentColor = if (dimmed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.width(64.dp).heightIn(min = 72.dp).clearAndSetSemantics { },
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 8.dp)) {
            Text(date.format(WEEKDAY_SHORT).trimEnd('.').uppercase(SPANISH), style = MaterialTheme.typography.labelSmall)
            Text("${date.dayOfMonth}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(date.format(MONTH_SHORT).trimEnd('.').uppercase(SPANISH), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripFormDialog(
    title: String,
    form: TripForm,
    onNameChange: (String) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onNotesChange: (String) -> Unit,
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
                    label = "Nombre (por ejemplo, «Día en el lago»)",
                    error = form.nameError,
                    testTag = "itinerario_nombre",
                    enabled = !form.isSending,
                )
                Text("Fecha de la visita", style = MaterialTheme.typography.labelMedium)
                OutlinedButton(onClick = { pickingDate = true }, enabled = !form.isSending, modifier = Modifier.testTag("itinerario_fecha")) {
                    Text(form.date.toSpanishText())
                }
                form.dateError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                OutlinedTextField(
                    value = form.notes,
                    onValueChange = onNotesChange,
                    label = { Text("Notas (opcional)") },
                    placeholder = { Text("Qué llevar, horarios, con quién vas…") },
                    isError = form.notesError != null,
                    supportingText = {
                        Text(form.notesError ?: "${form.notes.trim().length}/${TripForm.NOTES_MAX}")
                    },
                    minLines = 2,
                    maxLines = 4,
                    enabled = !form.isSending,
                    modifier = Modifier.fillMaxWidth().testTag("itinerario_notas"),
                )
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
