package pe.edu.unap.explorepuno.feature.administracion

import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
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
import pe.edu.unap.explorepuno.domain.model.AdminReview
import pe.edu.unap.explorepuno.domain.model.ReviewFilter

// Pestaña Reseñas: moderar (ocultar con motivo o volver a mostrar).
@Composable
internal fun ReviewsTab(viewModel: AdminReviewsViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val busyId by viewModel.busyId.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val dialog by viewModel.dialog.collectAsStateWithLifecycle()

    TabBody(viewModel) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 16.dp)) {
            ReviewFilter.entries.forEach { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { viewModel.setFilter(option) },
                    label = { Text(option.label) },
                    modifier = Modifier.testTag("admin_filtro_${option.name.lowercase()}"),
                )
            }
        }
        AdminList(items, viewModel::load) { review ->
            ReviewRow(
                review = review,
                busy = busyId == review.id,
                onHide = { viewModel.askHide(review) },
                onShow = { viewModel.show(review) },
            )
        }
    }

    dialog?.let {
        ReasonDialogView(
            dialog = it,
            label = "Motivo (lo verá el autor)",
            confirmLabel = "Ocultar",
            onReasonChange = viewModel::onReasonChange,
            onConfirm = viewModel::confirmHide,
            onDismiss = viewModel::dismissDialog,
        )
    }
}

@Composable
private fun ReviewRow(review: AdminReview, busy: Boolean, onHide: () -> Unit, onShow: () -> Unit) {
    AdminCard(testTag = "admin_resena_${review.id}") {
        Text(review.placeName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("${"★".repeat(review.rating)}${"☆".repeat(5 - review.rating.coerceIn(0, 5))} · ${review.author}")
        if (review.comment.isNotBlank()) Text(review.comment)
        if (review.isHidden) {
            Text(
                "Oculta: ${review.moderationReason ?: "sin motivo"}",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = onShow, enabled = !busy) { Text("Volver a mostrar") }
        } else {
            OutlinedButton(onClick = onHide, enabled = !busy) { Text("Ocultar") }
        }
    }
}

// ---------------------------------------------------------------- Solicitudes
