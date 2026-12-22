package pe.edu.unap.explorepuno.feature.resenas

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.roundToInt
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.PlaceReviews
import pe.edu.unap.explorepuno.domain.model.Review
import pe.edu.unap.explorepuno.domain.model.ReviewListFilter
import pe.edu.unap.explorepuno.domain.model.ReviewOrder
import pe.edu.unap.explorepuno.core.designsystem.component.ratingDescription
import pe.edu.unap.explorepuno.core.designsystem.component.ratingText
fun stars(rating: Int): String = "★".repeat(rating) + "☆".repeat(5 - rating)

/** Sección de reseñas al final de la ficha (I4, boceto P-02). Va dentro del scroll de la ficha. */
@Composable
fun ReviewsSection(
    state: PlaceReviewsUiState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOrder: (ReviewOrder) -> Unit,
    onStars: (Int) -> Unit,
    onWrite: () -> Unit,
    onDelete: () -> Unit,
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
                filter = state.filter,
                onOrder = onOrder,
                onStars = onStars,
                isSignedIn = state.isSignedIn,
                isLoadingMore = state.isLoadingMore,
                onLoadMore = onLoadMore,
                onWrite = onWrite,
                onDelete = onDelete,
                onOpenLogin = onOpenLogin,
            )
        }
    }
}

@Composable
private fun ReviewsContent(
    data: PlaceReviews,
    filter: ReviewListFilter,
    onOrder: (ReviewOrder) -> Unit,
    onStars: (Int) -> Unit,
    isSignedIn: Boolean,
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit,
    onWrite: () -> Unit,
    onDelete: () -> Unit,
    onOpenLogin: () -> Unit,
) {
    RatingSummary(data)
    when {
        !isSignedIn -> OutlinedButton(onClick = onOpenLogin) { Text("Inicia sesión para dejar tu reseña") }
        data.mine == null -> Button(onClick = onWrite, modifier = Modifier.testTag("resena_escribir")) { Text("Escribir una reseña") }
        else -> Card(modifier = Modifier.fillMaxWidth().testTag("resena_propia")) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Tu reseña", fontWeight = FontWeight.Bold)
                ReviewDate(data.mine)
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
    // Con una sola reseña no hay nada que ordenar ni filtrar.
    if (data.count > 1) ReviewFilters(filter, onOrder, onStars)
    val others = data.reviews.filterNot { it.isOwn }
    if (others.isEmpty()) {
        when {
            data.count > 1 && filter.stars != null ->
                Text("No hay otras reseñas de ${filter.stars} " + if (filter.stars == 1) "estrella." else "estrellas.")
            data.mine == null -> Text("Nadie ha opinado todavía. ¡Sé el primero!")
        }
    }
    others.forEach { review ->
        ReviewCard(review)
    }
    if (data.hasMore) {
        TextButton(onClick = onLoadMore, enabled = !isLoadingMore) { Text(if (isLoadingMore) "Cargando…" else "Ver más reseñas") }
    }
}

/** Orden y estrellas en una fila que se desliza. */
@Composable
private fun ReviewFilters(filter: ReviewListFilter, onOrder: (ReviewOrder) -> Unit, onStars: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("resenas_filtros"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ReviewOrder.entries.forEach { order ->
            FilterChip(selected = filter.order == order, onClick = { onOrder(order) }, label = { Text(order.label) })
        }
        (5 downTo 1).forEach { value ->
            FilterChip(
                selected = filter.stars == value,
                onClick = { onStars(value) },
                label = {
                    Text("$value ★", modifier = Modifier.semantics { contentDescription = "Solo $value de 5 estrellas" })
                },
            )
        }
    }
}

/** Promedio grande con sus estrellas y, al lado, el desglose. TalkBack lee el promedio como una sola frase. */
@Composable
private fun RatingSummary(data: PlaceReviews) {
    val average = data.average
    if (average == null || data.count == 0) {
        Text(ratingText(average, data.count), style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("resenas_promedio"))
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .testTag("resenas_promedio")
                .clearAndSetSemantics { contentDescription = ratingDescription(average, data.count) },
        ) {
            Text(
                "%.1f".format(Locale.ROOT, average),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(stars(average.roundToInt().coerceIn(1, 5)), color = MaterialTheme.colorScheme.primary)
            Text(
                "${data.count} " + if (data.count == 1) "reseña" else "reseñas",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (data.distribution.isNotEmpty()) RatingDistribution(data.distribution, Modifier.weight(1f))
    }
}

/** Reseña de otra persona: inicial, nombre, fecha, estrellas y comentario. */
@Composable
private fun ReviewCard(review: Review) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(40.dp).clearAndSetSemantics { },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(review.author.trim().take(1).uppercase(), fontWeight = FontWeight.Bold)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(review.author, fontWeight = FontWeight.Bold)
                ReviewDate(review)
                ReviewBody(review)
            }
        }
    }
}

/** Una barra por calificación, de 5 a 1 estrellas. TalkBack lee cada fila como una sola frase (RNF-02). */
@Composable
private fun RatingDistribution(distribution: Map<Int, Int>, modifier: Modifier = Modifier) {
    val total = distribution.values.sum().coerceAtLeast(1)
    Column(modifier = modifier.testTag("resenas_distribucion"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        (5 downTo 1).forEach { value ->
            val count = distribution[value] ?: 0
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics {
                    contentDescription = "$value de 5 estrellas: $count " + if (count == 1) "reseña" else "reseñas"
                },
            ) {
                Text("$value ★", style = MaterialTheme.typography.labelMedium)
                LinearProgressIndicator(progress = { count.toFloat() / total }, modifier = Modifier.weight(1f))
                Text("$count", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun ReviewDate(review: Review) {
    val text = listOfNotNull(review.createdAt?.let { reviewDateText(it) }, "Editada".takeIf { review.isEdited }).joinToString(" · ")
    if (text.isEmpty()) return
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
