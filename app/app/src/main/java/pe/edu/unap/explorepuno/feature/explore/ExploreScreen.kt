package pe.edu.unap.explorepuno.feature.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.core.designsystem.component.CityCard
import pe.edu.unap.explorepuno.core.designsystem.component.EmptyState
import pe.edu.unap.explorepuno.core.designsystem.component.ErrorState
import pe.edu.unap.explorepuno.core.designsystem.component.InlineError
import pe.edu.unap.explorepuno.core.designsystem.component.LoadingState
import pe.edu.unap.explorepuno.core.designsystem.component.OfflineBanner
import pe.edu.unap.explorepuno.core.designsystem.component.RoamReadyTextField
import pe.edu.unap.explorepuno.core.designsystem.component.SyncStatusBanner

@Composable
fun ExploreRoute(
    onOpenCity: (String) -> Unit,
    viewModel: ExploreViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ExploreScreen(
        uiState = uiState,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onRefresh = viewModel::refresh,
        onDismissError = viewModel::dismissError,
        onOpenCity = onOpenCity,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    uiState: ExploreUiState,
    onSearchQueryChanged: (String) -> Unit,
    onRefresh: () -> Unit,
    onDismissError: () -> Unit,
    onOpenCity: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (!uiState.isOnline) OfflineBanner()
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RoamReadyTextField(
                value = uiState.query,
                onValueChange = onSearchQueryChanged,
                label = "Busca ciudades o países",
            )
            SyncStatusBanner(
                cacheStatus = uiState.cacheStatus,
                lastSyncText = uiState.lastSyncText,
                isRefreshing = uiState.isRefreshing,
                onRefresh = onRefresh,
            )
        }

        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (uiState.errorMessage != null && uiState.cities.isNotEmpty()) {
                    item {
                        InlineError(
                            message = uiState.errorMessage,
                            onDismiss = onDismissError,
                        )
                    }
                }
                when {
                    uiState.isLoading && uiState.cities.isEmpty() -> item { LoadingState() }
                    uiState.errorMessage != null && uiState.cities.isEmpty() -> item {
                        ErrorState(message = uiState.errorMessage, onRetry = onRefresh)
                    }
                    uiState.cities.isEmpty() -> item {
                        EmptyState(
                            title = if (uiState.query.isBlank()) "No hay ciudades descargadas" else "Sin resultados",
                            message = if (uiState.query.isBlank()) {
                                "Conéctate una vez y actualiza para descargar las guías."
                            } else {
                                "Prueba con otra ciudad, país o palabra."
                            },
                            actionLabel = if (uiState.query.isBlank()) "Actualizar" else null,
                            onAction = if (uiState.query.isBlank()) onRefresh else null,
                        )
                    }
                    else -> items(uiState.cities, key = CityUiModel::id) { city ->
                        CityCard(
                            cityId = city.id,
                            name = city.name,
                            country = city.country,
                            description = city.description,
                            imageUrl = city.imageUrl,
                            lastUpdatedText = city.lastUpdatedText,
                            cacheStatus = city.cacheStatus,
                            onClick = { onOpenCity(city.id) },
                        )
                    }
                }
            }
        }
    }
}
