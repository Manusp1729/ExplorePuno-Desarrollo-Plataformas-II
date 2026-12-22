package pe.edu.unap.explorepuno.feature.itinerarios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import pe.edu.unap.explorepuno.R
import pe.edu.unap.explorepuno.core.designsystem.travel.TravelIcon
import pe.edu.unap.explorepuno.core.designsystem.component.FormTextField

/** Hoja inferior común de I3. Mientras se envía algo no se cierra, para no perder un posible error. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TravelSheet(isSending: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val sending by rememberUpdatedState(isSending)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { it != SheetValue.Hidden || !sending },
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            content = content,
        )
    }
}

@Composable
fun TripFormSheet(
    title: String,
    form: TripForm,
    onNameChange: (String) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onNotesChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TravelSheet(isSending = form.isSending, onDismiss = onDismiss) {
        TripFormFields(title, form, onNameChange, onDateChange, onNotesChange)
        SheetActions(isSending = form.isSending, confirmLabel = "Guardar", onConfirm = onConfirm, onCancel = onDismiss)
    }
}

/** Nombre, fecha y notas: los usan "Nuevo itinerario", "Editar" y "Crear uno nuevo" desde un lugar. */
@Composable
fun TripFormFields(
    title: String,
    form: TripForm,
    onNameChange: (String) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onNotesChange: (String) -> Unit,
) {
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        FormTextField(
            value = form.name,
            onValueChange = onNameChange,
            label = "Nombre",
            error = form.nameError,
            testTag = "itinerario_nombre",
            enabled = !form.isSending,
        )
        OutlinedCard(
            onClick = { pickingDate = true },
            enabled = !form.isSending,
            shape = MaterialTheme.shapes.extraSmall,
            modifier = Modifier.fillMaxWidth().testTag("itinerario_fecha"),
        ) {
            Row(
                modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TravelIcon(R.drawable.ic_viaje_calendario, Modifier.size(22.dp), MaterialTheme.colorScheme.primary)
                Column {
                    Text("Fecha de la visita", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(form.date.toSpanishText(), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        form.dateError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        NoteField(
            value = form.notes,
            onValueChange = onNotesChange,
            label = "Notas (opcional)",
            placeholder = "Hora de salida, qué llevar, reservas…",
            maxLength = TripForm.MAX_NOTES,
            error = form.notesError,
            enabled = !form.isSending,
            testTag = "itinerario_notas",
        )
        form.error?.let { SheetError(it) }
    }
    if (pickingDate) {
        VisitDatePicker(date = form.date, onPick = onDateChange, onClose = { pickingDate = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisitDatePicker(date: LocalDate, onPick: (LocalDate) -> Unit, onClose: () -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onClose,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                onClose()
            }) { Text("Aceptar") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancelar") } },
    ) { DatePicker(state = state) }
}

/** Texto libre con contador, para las notas del itinerario y de cada parada. */
@Composable
fun NoteField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    maxLength: Int,
    error: String?,
    enabled: Boolean,
    testTag: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        isError = error != null,
        supportingText = {
            Row {
                Text(error.orEmpty(), modifier = Modifier.weight(1f))
                Text("${value.trim().length}/$maxLength")
            }
        },
        minLines = 3,
        maxLines = 6,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth().testTag(testTag),
    )
}

@Composable
fun SheetError(message: String) {
    Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
}

@Composable
fun SheetActions(isSending: Boolean, confirmLabel: String, onConfirm: () -> Unit, onCancel: () -> Unit, cancelLabel: String = "Cancelar") {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onCancel, enabled = !isSending) { Text(cancelLabel) }
        Button(onClick = onConfirm, enabled = !isSending, modifier = Modifier.testTag("itinerario_guardar")) {
            Text(if (isSending) "Guardando…" else confirmLabel)
        }
    }
}

/** Nota de una parada: "comprar entradas", "llevar abrigo". Vaciarla y guardar la borra. */
@Composable
fun StopNoteSheet(form: StopNoteForm, onChange: (String) -> Unit, onSave: () -> Unit, onDismiss: () -> Unit) {
    TravelSheet(isSending = form.isSending, onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Nota de ${form.placeName}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            NoteField(
                value = form.text,
                onValueChange = onChange,
                label = "Nota",
                placeholder = "Comprar entradas, llevar abrigo…",
                maxLength = StopNoteForm.MAX_LENGTH,
                error = null,
                enabled = !form.isSending,
                testTag = "parada_nota",
            )
            form.error?.let { SheetError(it) }
        }
        SheetActions(isSending = form.isSending, confirmLabel = "Guardar", onConfirm = onSave, onCancel = onDismiss)
    }
}
