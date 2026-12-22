package pe.edu.unap.explorepuno.feature.favoritos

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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.core.designsystem.component.InlineError
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.Geo
import pe.edu.unap.explorepuno.feature.catalogo.CatalogPlaceCard

/** Pestaña Favoritos (I4): lo guardado y, debajo, recomendaciones que dicen por qué. */
@Composable
fun FavoritesRoute(
    onOpenPlace: (Int) -> Unit,
    onOpenLogin: () -> Unit,
    viewModel: FavoritesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("favoritos"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { SectionTitle("Mis favoritos") }
        state.actionError?.let { item { InlineError(message = it, onDismiss = viewModel::clearError) } }
        if (!state.isSignedIn) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Inicia sesión para guardar lugares. Tus favoritos se quedan en tu cuenta aunque cierres la app.")
                    OutlinedButton(onClick = onOpenLogin) { Text("Iniciar sesión") }
                }
            }
        } else {
            when (val favorites = state.favorites) {
                is UiState.Success -> items(favorites.data, key = { "fav_${it.id}" }) { place ->
                    Column {
                        CatalogPlaceCard(place = place, onClick = { onOpenPlace(place.id) })
                        TextButton(onClick = { viewModel.remove(place.id) }, modifier = Modifier.testTag("quitar_favorito_${place.id}")) {
                            Text("Quitar de favoritos")
                        }
                    }
                }
                else -> item { UiStateContent(state = favorites, onRetry = viewModel::load, loadingMessage = "Cargando favoritos…") {} }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
                SectionTitle("Recomendados para ti", Modifier.weight(1f))
                TextButton(onClick = viewModel::toggleRules, modifier = Modifier.testTag("reglas_recomendacion")) {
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
                    onClick = viewModel::toggleSortByDistance,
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
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(item.recommendation.place.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            AssistChip(onClick = {}, label = { Text(item.recommendation.rule.label) })
                        }
                        Text(item.recommendation.reason, style = MaterialTheme.typography.bodySmall)
                        item.distanceMeters?.let { Text("A ${Geo.formatDistance(it)} de ti", style = MaterialTheme.typography.labelMedium) }
                    }
                }
            }
            else -> item { UiStateContent(state = recs, onRetry = viewModel::load, loadingMessage = "Buscando recomendaciones…") {} }
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleLarge, modifier = modifier.semantics { heading() })
}
