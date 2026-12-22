package pe.edu.unap.explorepuno.feature.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import pe.edu.unap.explorepuno.core.designsystem.component.PlaceArtwork
import pe.edu.unap.explorepuno.core.designsystem.component.RoamReadyTextField
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.domain.model.CatalogPlace
import pe.edu.unap.explorepuno.domain.model.PlaceType

@Composable
fun CatalogRoute(
    onOpenPlace: (Int) -> Unit,
    viewModel: CatalogViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CatalogScreen(
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onTypeSelected = viewModel::onTypeSelected,
        onCategorySelected = viewModel::onCategorySelected,
        onClearFilters = viewModel::clearFilters,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadMore,
        onOpenPlace = onOpenPlace,
    )
}

/** Explorar (boceto P-01): buscador, filtros y tarjetas de atractivos y negocios. */
@Composable
fun CatalogScreen(
    uiState: CatalogUiState,
    onQueryChange: (String) -> Unit,
    onTypeSelected: (PlaceType?) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenPlace: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RoamReadyTextField(
                value = uiState.filter.query,
                onValueChange = onQueryChange,
                label = "Busca atractivos, negocios o distritos",
                testTag = "explorar_buscar",
            )
        }
        TypeChips(selected = uiState.filter.type, onSelected = onTypeSelected)
        if (uiState.visibleCategories.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.testTag("explorar_categorias"),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = uiState.filter.categorySlug == null,
                        onClick = { onCategorySelected(null) },
                        label = { Text("Todas las categorías") },
                    )
                }
                items(uiState.visibleCategories, key = { it.id }) { category ->
                    FilterChip(
                        selected = uiState.filter.categorySlug == category.slug,
                        onClick = { onCategorySelected(category.slug) },
                        label = { Text(category.name) },
                    )
                }
            }
        }

        UiStateContent(
            state = uiState.results,
            onRetry = onRetry,
            loadingMessage = "Buscando lugares…",
            emptyActionLabel = if (uiState.hasActiveFilters) "Quitar filtros" else "Actualizar",
            onEmptyAction = if (uiState.hasActiveFilters) onClearFilters else onRetry,
        ) { places ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("explorar_lista"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        text = resultCountText(places.size, uiState.total),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(places, key = { it.id }) { place ->
                    CatalogPlaceCard(place = place, onClick = { onOpenPlace(place.id) })
                }
                item {
                    LoadMoreFooter(
                        hasMore = uiState.hasMore,
                        isLoading = uiState.isLoadingMore,
                        error = uiState.loadMoreError,
                        onLoadMore = onLoadMore,
                    )
                }
            }
        }
    }
}

private fun resultCountText(shown: Int, total: Int): String = when {
    total == 1 -> "1 lugar"
    shown < total -> "Mostrando $shown de $total lugares"
    else -> "$total lugares"
}

@Composable
private fun TypeChips(selected: PlaceType?, onSelected: (PlaceType?) -> Unit) {
    val options = listOf(null to "Todos", PlaceType.ATRACTIVO to "Atractivos", PlaceType.NEGOCIO to "Negocios")
    LazyRow(
        modifier = Modifier.testTag("explorar_tipos"),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(options, key = { it.second }) { (type, label) ->
            FilterChip(selected = selected == type, onClick = { onSelected(type) }, label = { Text(label) })
        }
    }
}

@Composable
private fun LoadMoreFooter(hasMore: Boolean, isLoading: Boolean, error: String?, onLoadMore: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        when {
            isLoading -> CircularProgressIndicator()
            error != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = onLoadMore) { Text("Reintentar") }
            }
            hasMore -> OutlinedButton(onClick = onLoadMore, modifier = Modifier.testTag("explorar_cargar_mas")) {
                Text("Cargar más")
            }
            else -> Unit
        }
    }
}

@Composable
fun CatalogPlaceCard(place: CatalogPlace, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lugar_${place.id}")
            .clickable(onClickLabel = "Abrir ficha", onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer),
        ) {
            if (place.mainImageUrl != null) {
                AsyncImage(
                    model = place.mainImageUrl,
                    contentDescription = "Foto de ${place.name}",
                    modifier = Modifier.fillMaxWidth().height(170.dp),
                    contentScale = ContentScale.Crop,
                )
            } else {
                PlaceArtwork(categorySlug = place.category?.slug, modifier = Modifier.fillMaxWidth().height(170.dp))
            }
        }
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                place.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOfNotNull(place.type.label, place.category?.name, place.district).joinToString(" · "),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    ratingText(place.rating, place.reviewCount),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.semantics { contentDescription = ratingDescription(place.rating, place.reviewCount) },
                )
                if (place.isDemo) DemoLabel()
            }
        }
    }
}

/** Los datos de demostración deben verse como tales (guía: datos demo identificados). */
@Composable
fun DemoLabel() {
    Text(
        "Dato de demostración",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.tertiary,
    )
}

fun ratingText(rating: Double?, count: Int): String =
    if (rating == null || count == 0) "Sin reseñas aún" else "★ %.1f (%d)".format(java.util.Locale.ROOT, rating, count)

fun ratingDescription(rating: Double?, count: Int): String =
    if (rating == null || count == 0) "Sin reseñas aún" else "Calificación %.1f de 5, %d reseñas".format(java.util.Locale.ROOT, rating, count)
