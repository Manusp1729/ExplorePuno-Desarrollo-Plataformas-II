package pe.edu.unap.explorepuno.feature.negocios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.domain.model.Business
import pe.edu.unap.explorepuno.domain.model.ChangeRequest
import pe.edu.unap.explorepuno.domain.model.ChangeRequestStatus
import pe.edu.unap.explorepuno.core.designsystem.component.FormTextField
/** Mis negocios (I2, RF-13, boceto P-06). Solo se muestra al RESPONSABLE. */
@Composable
fun MyBusinessesRoute(viewModel: MyBusinessesViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MyBusinessesScreen(
        uiState = uiState,
        onRetry = viewModel::load,
        onOpenForm = viewModel::openForm,
        onDismissMessage = viewModel::clearMessage,
    )
    uiState.form?.let { form ->
        ChangeRequestDialog(
            form = form,
            onPhoneChange = viewModel::onPhoneChange,
            onScheduleChange = viewModel::onScheduleChange,
            onWebsiteChange = viewModel::onWebsiteChange,
            onDescriptionChange = viewModel::onDescriptionChange,
            onSend = viewModel::send,
            onDismiss = viewModel::dismissForm,
        )
    }
}

@Composable
fun MyBusinessesScreen(
    uiState: MyBusinessesUiState,
    onRetry: () -> Unit,
    onOpenForm: (Business) -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    UiStateContent(
        state = uiState.businesses,
        onRetry = onRetry,
        modifier = modifier,
        loadingMessage = "Cargando tus negocios…",
        emptyActionLabel = "Actualizar",
        onEmptyAction = onRetry,
    ) { businesses ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("mis_negocios_lista"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            uiState.message?.let { message ->
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(message)
                            TextButton(onClick = onDismissMessage) { Text("Cerrar") }
                        }
                    }
                }
            }
            item {
                Text(
                    "Los cambios que pidas no se publican hasta que el administrador los apruebe.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(businesses, key = { it.detail.summary.id }) { business ->
                BusinessCard(business = business, onRequestChange = { onOpenForm(business) })
            }
        }
    }
}

@Composable
private fun BusinessCard(business: Business, onRequestChange: () -> Unit) {
    val detail = business.detail
    Card(modifier = Modifier.fillMaxWidth().testTag("negocio_${detail.summary.id}")) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(detail.summary.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                listOfNotNull(detail.summary.category?.name, detail.summary.district, statusLabel(business.status))
                    .joinToString(" · "),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CurrentValue("Teléfono", detail.phone)
            CurrentValue("Horario", detail.schedule)
            CurrentValue("Sitio web", detail.website)

            if (business.hasPendingRequest) {
                Text(
                    "Tienes una solicitud pendiente. Podrás pedir otro cambio cuando el administrador la revise.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            OutlinedButton(
                onClick = onRequestChange,
                enabled = !business.hasPendingRequest,
                modifier = Modifier.testTag("pedir_cambio_${detail.summary.id}"),
            ) { Text("Pedir un cambio") }

            if (business.requests.isNotEmpty()) {
                HorizontalDivider()
                Text("Solicitudes recientes", style = MaterialTheme.typography.titleSmall)
                business.requests.forEach { RequestItem(it) }
            }
        }
    }
}

@Composable
private fun CurrentValue(label: String, value: String?) {
    Text("$label: ${value ?: "sin dato"}", style = MaterialTheme.typography.bodyMedium)
}

private fun statusLabel(status: String): String = when (status) {
    "PUBLICADO" -> "Publicado"
    "OCULTO" -> "Oculto por el administrador"
    "BORRADOR" -> "Borrador"
    else -> status
}

@Composable
private fun RequestItem(request: ChangeRequest) {
    val color = when (request.status) {
        ChangeRequestStatus.PENDIENTE -> MaterialTheme.colorScheme.tertiaryContainer
        ChangeRequestStatus.APROBADA -> MaterialTheme.colorScheme.primaryContainer
        ChangeRequestStatus.RECHAZADA -> MaterialTheme.colorScheme.errorContainer
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = color),
        modifier = Modifier.fillMaxWidth().testTag("solicitud_${request.id}"),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(request.status.label, fontWeight = FontWeight.Bold)
            request.changes.forEach { (field, value) ->
                Text("$field: $value", style = MaterialTheme.typography.bodySmall, maxLines = 3)
            }
            request.rejectionReason?.let { Text("Motivo: $it", style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun ChangeRequestDialog(
    form: ChangeRequestForm,
    onPhoneChange: (String) -> Unit,
    onScheduleChange: (String) -> Unit,
    onWebsiteChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onSend: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!form.isSending) onDismiss() },
        title = { Text("Pedir un cambio en ${form.businessName}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    "Cambia solo lo que quieras corregir. Un campo vacío se deja como está.",
                    style = MaterialTheme.typography.bodySmall,
                )
                FormTextField(
                    value = form.phone,
                    onValueChange = onPhoneChange,
                    label = "Teléfono",
                    error = form.fieldErrors["telefono"],
                    testTag = "solicitud_telefono",
                    keyboardType = KeyboardType.Phone,
                    enabled = !form.isSending,
                )
                FormTextField(
                    value = form.schedule,
                    onValueChange = onScheduleChange,
                    label = "Horario",
                    error = form.fieldErrors["horario"],
                    testTag = "solicitud_horario",
                    enabled = !form.isSending,
                )
                FormTextField(
                    value = form.website,
                    onValueChange = onWebsiteChange,
                    label = "Sitio web (https://…)",
                    error = form.fieldErrors["sitioWeb"],
                    testTag = "solicitud_web",
                    keyboardType = KeyboardType.Uri,
                    enabled = !form.isSending,
                )
                val descriptionError = form.fieldErrors["descripcion"]
                OutlinedTextField(
                    value = form.description,
                    onValueChange = onDescriptionChange,
                    label = { Text("Descripción") },
                    isError = descriptionError != null,
                    supportingText = descriptionError?.let { { Text(it) } },
                    enabled = !form.isSending,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp).testTag("solicitud_descripcion"),
                )
                form.error?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onSend, enabled = !form.isSending, modifier = Modifier.testTag("solicitud_enviar")) {
                Text(if (form.isSending) "Enviando…" else "Enviar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !form.isSending) { Text("Cancelar") }
        },
    )
}
