package pe.edu.unap.explorepuno.feature.places

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.core.designsystem.component.CategoryFilterChips
import pe.edu.unap.explorepuno.core.designsystem.component.EmptyState
import pe.edu.unap.explorepuno.core.designsystem.component.ErrorState
import pe.edu.unap.explorepuno.core.designsystem.component.InlineError
import pe.edu.unap.explorepuno.core.designsystem.component.LoadingState
import pe.edu.unap.explorepuno.core.designsystem.component.OfflineBanner
import pe.edu.unap.explorepuno.core.designsystem.component.PlaceCard
import pe.edu.unap.explorepuno.core.designsystem.component.RoamReadyTextField
import pe.edu.unap.explorepuno.core.designsystem.component.SyncStatusBanner
import pe.edu.unap.explorepuno.domain.model.PlaceCategory

@Composable
fun PlacesRoute(viewModel: PlacesViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PlacesScreen(
        uiState = uiState,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onCategorySelected = viewModel::onCategorySelected,
        onRefresh = viewModel::refresh,
        onSaveToggled = viewModel::onSaveToggled,
        onDismissError = viewModel::dismissError,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlacesScreen(
    uiState: PlacesUiState,
    onSearchQueryChanged: (String) -> Unit,
    onCategorySelected: (PlaceCategory?) -> Unit,
    onRefresh: () -> Unit,
    onSaveToggled: (PlaceUiModel) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (!uiState.isOnline) OfflineBanner()
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Explora ${uiState.cityName}", style = MaterialTheme.typography.headlineSmall)
            RoamReadyTextField(
                value = uiState.query,
                onValueChange = onSearchQueryChanged,
                label = "Busca lugares",
                testTag = "place_search",
            )
            SyncStatusBanner(
                cacheStatus = uiState.cacheStatus,
                lastSyncText = uiState.lastSyncText,
                isRefreshing = uiState.isRefreshing,
                onRefresh = onRefresh,
            )
        }
        CategoryFilterChips(
            selectedCategory = uiState.selectedCategory,
            onCategorySelected = onCategorySelected,
        )
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (uiState.errorMessage != null && uiState.places.isNotEmpty()) {
                    item { InlineError(uiState.errorMessage, onDismissError) }
                }
                when {
                    uiState.isLoading -> item { LoadingState(message = "Cargando lugares descargados…") }
                    uiState.errorMessage != null && uiState.places.isEmpty() -> item {
                        ErrorState(uiState.errorMessage, onRefresh)
                    }
                    uiState.places.isEmpty() -> item {
                        EmptyState(
                            title = "No se encontraron lugares",
                            message = if (uiState.query.isNotBlank() || uiState.selectedCategory != null) {
                                "Prueba con otra búsqueda o categoría."
                            } else {
                                "Actualiza con conexión para descargar los lugares de esta ciudad."
                            },
                        )
                    }
                    else -> items(uiState.places, key = PlaceUiModel::id) { place ->
                        PlaceCard(
                            placeId = place.id,
                            name = place.name,
                            description = place.description,
                            categoryText = place.categoryText,
                            imageUrl = place.imageUrl,
                            ratingText = place.ratingText,
                            isSaved = place.isSaved,
                            onSavedToggle = { onSaveToggled(place) },
                        )
                    }
                }
            }
        }
    }
}
