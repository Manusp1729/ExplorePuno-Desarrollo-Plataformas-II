package pe.edu.unap.explorepuno.feature.administracion

import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.domain.model.PendingChangeRequest

// Pestaña Solicitudes: cambios que pidieron los responsables de negocio.
@Composable
internal fun RequestsTab(viewModel: AdminRequestsViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val busyId by viewModel.busyId.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()

    TabBody(viewModel) {
        AdminList(items, viewModel::load) { request ->
            RequestRow(
                request = request,
                busy = busyId == request.id,
                onApprove = { viewModel.approve(request) },
                onReject = { viewModel.askReject(request) },
            )
        }
    }

    dialog?.let {
        ReasonDialogView(
            dialog = it,
            label = "Motivo del rechazo",
            confirmLabel = "Rechazar",
            onReasonChange = viewModel::onReasonChange,
            onConfirm = viewModel::confirmReject,
            onDismiss = viewModel::dismissDialog,
        )
    }
}

@Composable
private fun RequestRow(request: PendingChangeRequest, busy: Boolean, onApprove: () -> Unit, onReject: () -> Unit) {
    AdminCard(testTag = "admin_solicitud_${request.id}") {
        Text(request.placeName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Propuesto por ${request.requester}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        request.request.changes.forEach { (field, value) ->
            Text("• $field: $value", style = MaterialTheme.typography.bodyMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onApprove, enabled = !busy, modifier = Modifier.testTag("admin_aprobar_${request.id}")) {
                Text("Aprobar")
            }
            OutlinedButton(onClick = onReject, enabled = !busy) { Text("Rechazar") }
        }
    }
}

// ---------------------------------------------------------------- Catálogo
