package pe.edu.unap.explorepuno.feature.recomendaciones

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import pe.edu.unap.explorepuno.core.designsystem.component.PlaceArtwork
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.CatalogPlace
import pe.edu.unap.explorepuno.domain.model.Geo

/**
 * Sección «Recomendados para ti» (I4, RF-12): cada tarjeta muestra la regla que la eligió y,
 * con «¿Cómo se eligen?», la lista de reglas transparentes. Se dibuja dentro de la pestaña Favoritos.
 */
fun LazyListScope.recommendationsSection(
    state: RecommendationsUiState,
    onOpenPlace: (Int) -> Unit,
    onToggleRules: () -> Unit,
    onToggleSortByDistance: () -> Unit,
    onRetry: () -> Unit,
) {
    item {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
            Text(
                "Recomendados para ti",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            TextButton(onClick = onToggleRules, modifier = Modifier.testTag("reglas_recomendacion")) {
                Text(if (state.showRules) "Ocultar reglas" else "¿Cómo se eligen?")
            }
        }
    }
    if (state.showRules) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.rules.forEach { rule ->
                        Text("• ${rule.rule.label}: ${rule.description}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
    if (state.canSortByDistance) {
        item {
            FilterChip(
                selected = state.sortByDistance,
                onClick = onToggleSortByDistance,
                label = { Text("Ordenar por cercanía") },
            )
        }
    }
    when (val recs = state.recommendations) {
        is UiState.Success -> items(state.visibleRecommendations, key = { "rec_${it.recommendation.place.id}" }) { item ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = "Abrir ficha") { onOpenPlace(item.recommendation.place.id) }
                    .testTag("recomendacion_${item.recommendation.place.id}"),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlaceThumbnail(item.recommendation.place)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            item.recommendation.place.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        RuleLabel(item.recommendation.rule.label)
                        Text(item.recommendation.reason, style = MaterialTheme.typography.bodySmall)
                        item.distanceMeters?.let { Text("A ${Geo.formatDistance(it)} de ti", style = MaterialTheme.typography.labelMedium) }
                    }
                }
            }
        }
        else -> item { UiStateContent(state = recs, onRetry = onRetry, loadingMessage = "Buscando recomendaciones…") {} }
    }
}

/** Miniatura decorativa: el nombre va al lado. La ilustración se ve si no hay foto o no carga (sin red). */
@Composable
private fun PlaceThumbnail(place: CatalogPlace) {
    Box(modifier = Modifier.size(96.dp).clip(MaterialTheme.shapes.medium)) {
        PlaceArtwork(categorySlug = place.category?.slug, modifier = Modifier.size(96.dp))
        if (place.mainImageUrl != null) {
            AsyncImage(
                model = place.mainImageUrl,
                contentDescription = null,
                modifier = Modifier.size(96.dp),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

/** Regla que eligió el lugar. Es solo informativa: no parece un botón ni TalkBack la anuncia como tal (RNF-02). */
@Composable
private fun RuleLabel(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}
