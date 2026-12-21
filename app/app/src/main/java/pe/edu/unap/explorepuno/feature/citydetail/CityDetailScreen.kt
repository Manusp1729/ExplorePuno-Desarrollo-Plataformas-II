package pe.edu.unap.explorepuno.feature.citydetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import pe.edu.unap.explorepuno.core.designsystem.component.CacheStatusChip
import pe.edu.unap.explorepuno.core.designsystem.component.ErrorState
import pe.edu.unap.explorepuno.core.designsystem.component.InlineError
import pe.edu.unap.explorepuno.core.designsystem.component.LoadingState
import pe.edu.unap.explorepuno.core.designsystem.component.OfflineBanner

@Composable
fun CityDetailRoute(
    onOpenPlaces: () -> Unit,
    viewModel: CityDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CityDetailScreen(
        uiState = uiState,
        onRefresh = viewModel::refresh,
        onDismissError = viewModel::dismissError,
        onOpenPlaces = onOpenPlaces,
    )
}

@Composable
fun CityDetailScreen(
    uiState: CityDetailUiState,
    onRefresh: () -> Unit,
    onDismissError: () -> Unit,
    onOpenPlaces: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (!uiState.isOnline) OfflineBanner()
        when {
            uiState.isLoading -> LoadingState(modifier = Modifier.fillMaxSize())
            uiState.city == null -> ErrorState(
                message = uiState.errorMessage ?: "La guía de esta ciudad no está disponible.",
                onRetry = onRefresh,
                modifier = Modifier.fillMaxSize(),
            )
            else -> CityDetailContent(
                uiState = uiState,
                onRefresh = onRefresh,
                onDismissError = onDismissError,
                onOpenPlaces = onOpenPlaces,
            )
        }
    }
}

@Composable
private fun CityDetailContent(
    uiState: CityDetailUiState,
    onRefresh: () -> Unit,
    onDismissError: () -> Unit,
    onOpenPlaces: () -> Unit,
) {
    val city = requireNotNull(uiState.city)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
            ) {
                AsyncImage(
                    model = city.imageUrl,
                    contentDescription = "Vista de ${city.name}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(city.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text(city.country, style = MaterialTheme.typography.titleMedium)
                    }
                    CacheStatusChip(city.cacheStatus)
                }
                Text(city.description, style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Descargada: ${city.lastUpdatedText} · Última sincronización: ${uiState.lastSyncText ?: "nunca"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = onRefresh, enabled = !uiState.isRefreshing) {
                    Text(if (uiState.isRefreshing) "Actualizando…" else "Actualizar guía")
                }
                if (uiState.errorMessage != null) {
                    InlineError(message = uiState.errorMessage, onDismiss = onDismissError)
                }
            }
        }
        item { SectionTitle("Consejos de viaje") }
        items(city.travelTips) { tip ->
            Text(
                text = "• $tip",
                modifier = Modifier.padding(horizontal = 24.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        item { SectionTitle("Lugares populares") }
        if (uiState.popularPlaces.isEmpty()) {
            item {
                Text(
                    "Todavía no hay lugares descargados.",
                    modifier = Modifier.padding(horizontal = 20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(uiState.popularPlaces, key = PlacePreviewUiModel::id) { place ->
                Card(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(place.name, style = MaterialTheme.typography.titleMedium)
                        Text("${place.category} · ★ ${place.rating}")
                    }
                }
            }
        }
        item {
            Button(
                onClick = onOpenPlaces,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Text("Ver todos los lugares")
            }
        }
        item { Box(Modifier.height(20.dp)) }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(horizontal = 20.dp),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
    )
}
