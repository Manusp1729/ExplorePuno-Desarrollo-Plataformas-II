package pe.edu.unap.explorepuno.feature.favoritos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.core.designsystem.component.InlineError
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.core.designsystem.component.CatalogPlaceCard
import pe.edu.unap.explorepuno.feature.recomendaciones.RecommendationsViewModel
import pe.edu.unap.explorepuno.feature.recomendaciones.recommendationsSection

/** Pestaña Favoritos (I4): lo guardado (feature/favoritos) y, debajo, recomendaciones que dicen por qué (feature/recomendaciones). */
@Composable
fun FavoritesRoute(
    onOpenPlace: (Int) -> Unit,
    onOpenLogin: () -> Unit,
    viewModel: FavoritesViewModel = hiltViewModel(),
    recommendations: RecommendationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val recommendationsState by recommendations.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        recommendations.refresh()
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
                        TextButton(onClick = { viewModel.remove(place.id, onRemoved = recommendations::refresh) }, modifier = Modifier.testTag("quitar_favorito_${place.id}")) {
                            Text("Quitar de favoritos")
                        }
                    }
                }
                else -> item { UiStateContent(state = favorites, onRetry = viewModel::load, loadingMessage = "Cargando favoritos…") {} }
            }
        }

        recommendationsSection(
            state = recommendationsState,
            onOpenPlace = onOpenPlace,
            onToggleRules = recommendations::toggleRules,
            onToggleSortByDistance = recommendations::toggleSortByDistance,
            onRetry = recommendations::load,
        )
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleLarge, modifier = modifier.semantics { heading() })
}
