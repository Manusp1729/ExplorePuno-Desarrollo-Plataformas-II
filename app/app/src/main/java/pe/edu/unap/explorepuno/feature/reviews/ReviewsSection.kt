package pe.edu.unap.explorepuno.feature.reviews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.PlaceReviews
import pe.edu.unap.explorepuno.domain.model.ReportReason
import pe.edu.unap.explorepuno.domain.model.Review
import pe.edu.unap.explorepuno.feature.catalog.ratingDescription
import pe.edu.unap.explorepuno.feature.catalog.ratingText

fun stars(rating: Int): String = "★".repeat(rating) + "☆".repeat(5 - rating)

/** Sección de reseñas al final de la ficha (I4, boceto P-02). Va dentro del scroll de la ficha. */
@Composable
fun ReviewsSection(
    state: PlaceReviewsUiState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onWrite: () -> Unit,
    onDelete: () -> Unit,
    onReport: (Int) -> Unit,
    onOpenLogin: () -> Unit,
    onClearMessage: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("resenas")) {
        HorizontalDivider()
        Text("Reseñas", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        (state.message ?: state.actionError)?.let { text ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                Text(
                    text,
                    color = if (state.actionError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClearMessage) { Text("Cerrar") }
            }
        }
        when (val reviews = state.reviews) {
            UiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.padding(end = 8.dp).sizeIn(maxWidth = 20.dp, maxHeight = 20.dp))
                Text("Cargando reseñas…")
            }
            is UiState.Error -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(reviews.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                TextButton(onClick = onRetry) { Text("Reintentar") }
            }
            is UiState.Empty -> Text(reviews.message)
            is UiState.Success -> ReviewsContent(
                data = reviews.data,
                isSignedIn = state.isSignedIn,
                isLoadingMore = state.isLoadingMore,
                onLoadMore = onLoadMore,
                onWrite = onWrite,
                onDelete = onDelete,
                onReport = onReport,
                onOpenLogin = onOpenLogin,
            )
        }
    }
}

@Composable
private fun ReviewsContent(
    data: PlaceReviews,
    isSignedIn: Boolean,
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit,
    onWrite: () -> Unit,
    onDelete: () -> Unit,
    onReport: (Int) -> Unit,
    onOpenLogin: () -> Unit,
) {
    Text(
        ratingText(data.average, data.count),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { contentDescription = ratingDescription(data.average, data.count) }.testTag("resenas_promedio"),
    )
    when {
        !isSignedIn -> OutlinedButton(onClick = onOpenLogin) { Text("Inicia sesión para dejar tu reseña") }
        data.mine == null -> Button(onClick = onWrite, modifier = Modifier.testTag("resena_escribir")) { Text("Escribir una reseña") }
        else -> Card(modifier = Modifier.fillMaxWidth().testTag("resena_propia")) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Tu reseña", fontWeight = FontWeight.Bold)
                ReviewBody(data.mine)
                if (data.mine.isHidden) {
                    Text(
                        "El administrador la ocultó" + (data.mine.moderationReason?.let { ": $it" } ?: "."),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onWrite, modifier = Modifier.testTag("resena_editar")) { Text("Editar") }
                    TextButton(onClick = onDelete, modifier = Modifier.testTag("resena_borrar")) { Text("Borrar") }
                }
            }
        }
    }
    val others = data.reviews.filterNot { it.isOwn }
    if (others.isEmpty() && data.mine == null) Text("Nadie ha opinado todavía. ¡Sé el primero!")
    others.forEach { review ->
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(review.author + if (review.isEdited) " · editada" else "", fontWeight = FontWeight.Bold)
            ReviewBody(review)
            when {
                review.isReported -> Text(
                    "Ya la reportaste",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                isSignedIn -> TextButton(
                    onClick = { onReport(review.id) },
                    modifier = Modifier
                        .semantics { contentDescription = "Reportar la reseña de ${review.author}" }
                        .testTag("resena_reportar_${review.id}"),
                ) { Text("Reportar") }
            }
        }
    }
    if (data.hasMore) {
        TextButton(onClick = onLoadMore, enabled = !isLoadingMore) { Text(if (isLoadingMore) "Cargando…" else "Ver más reseñas") }
    }
}

@Composable
private fun ReviewBody(review: Review) {
    Text(
        stars(review.rating),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { contentDescription = "${review.rating} de 5 estrellas" },
    )
    Text(review.comment)
}

@Composable
fun ReviewFormDialog(
    form: ReviewForm,
    onRating: (Int) -> Unit,
    onComment: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!form.isSending) onDismiss() },
        title = { Text(if (form.editingId == null) "Tu reseña" else "Editar tu reseña") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Calificación", style = MaterialTheme.typography.labelLarge)
                // Cada estrella es un botón de opción con su número, para TalkBack (RNF-02).
                Row(modifier = Modifier.selectableGroup()) {
                    (1..5).forEach { value ->
                        Text(
                            if (value <= form.rating) "★" else "☆",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .selectable(selected = form.rating == value, enabled = !form.isSending, role = Role.RadioButton) { onRating(value) }
                                .semantics { contentDescription = "$value de 5 estrellas" }
                                .testTag("estrella_$value")
                                .padding(8.dp),
                        )
                    }
                }
                form.ratingError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                OutlinedTextField(
                    value = form.comment,
                    onValueChange = onComment,
                    label = { Text("Comentario") },
                    isError = form.commentError != null,
                    supportingText = { Text(form.commentError ?: "${form.comment.trim().length}/1000") },
                    enabled = !form.isSending,
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("resena_comentario"),
                )
                form.error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
                }
            }
        },
        confirmButton = {
            Button(onClick = onSubmit, enabled = !form.isSending, modifier = Modifier.testTag("resena_publicar")) {
                Text(if (form.isSending) "Enviando…" else "Publicar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !form.isSending) { Text("Cancelar") } },
    )
}

/** Reportar una reseña ajena: motivo de una lista corta y detalle opcional. */
@Composable
fun ReportReviewDialog(
    form: ReportForm,
    onReason: (ReportReason) -> Unit,
    onDetail: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!form.isSending) onDismiss() },
        title = { Text("Reportar la reseña de ${form.author}") },
        text = {
            // Con texto grande el diálogo no entra completo: se puede desplazar (RNF-02).
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("El administrador la revisará. La otra persona no sabrá quién la reportó.")
                Column(modifier = Modifier.selectableGroup()) {
                    ReportReason.entries.forEach { reason ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minHeight = 48.dp)
                                .selectable(selected = form.reason == reason, enabled = !form.isSending, role = Role.RadioButton) { onReason(reason) }
                                .testTag("motivo_${reason.code}"),
                        ) {
                            RadioButton(selected = form.reason == reason, onClick = null, enabled = !form.isSending)
                            Text(reason.label)
                        }
                    }
                }
                form.reasonError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                OutlinedTextField(
                    value = form.detail,
                    onValueChange = onDetail,
                    label = { Text(if (form.reason == ReportReason.OTHER) "Explica el motivo" else "Detalle (opcional)") },
                    isError = form.detailError != null,
                    supportingText = { Text(form.detailError ?: "${form.detail.trim().length}/${ReportForm.MAX_DETAIL}") },
                    enabled = !form.isSending,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("reporte_detalle"),
                )
                form.error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
                }
            }
        },
        confirmButton = {
            Button(onClick = onSubmit, enabled = !form.isSending, modifier = Modifier.testTag("reporte_enviar")) {
                Text(if (form.isSending) "Enviando…" else "Reportar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !form.isSending) { Text("Cancelar") } },
    )
}

@Composable
fun DeleteReviewDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("¿Borrar tu reseña?") },
        text = { Text("Dejará de contar en el promedio. Puedes escribir otra después.") },
        confirmButton = { Button(onClick = onConfirm) { Text("Borrar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
