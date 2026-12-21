package pe.edu.unap.explorepuno.feature.saved

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.core.designsystem.component.EmptyState
import pe.edu.unap.explorepuno.core.designsystem.component.InlineError
import pe.edu.unap.explorepuno.core.designsystem.component.LoadingState
import pe.edu.unap.explorepuno.core.designsystem.component.OfflineBanner
import pe.edu.unap.explorepuno.core.designsystem.component.PlaceCard

@Composable
fun SavedRoute(
    onOpenCity: (String) -> Unit,
    viewModel: SavedViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SavedScreen(
        uiState = uiState,
        onRemove = viewModel::remove,
        onDismissError = viewModel::dismissError,
        onOpenCity = onOpenCity,
    )
}

@Composable
fun SavedScreen(
    uiState: SavedUiState,
    onRemove: (String) -> Unit,
    onDismissError: () -> Unit,
    onOpenCity: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (!uiState.isOnline) OfflineBanner()
        when {
            uiState.isLoading -> LoadingState(message = "Cargando lugares guardados…")
            uiState.groups.isEmpty() -> EmptyState(
                title = "Todavía no guardaste lugares",
                message = "Guarda un lugar para tener sus datos sin conexión.",
                modifier = Modifier.fillMaxSize(),
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (uiState.errorMessage != null) {
                    item { InlineError(uiState.errorMessage, onDismissError) }
                }
                uiState.groups.forEach { group ->
                    item(key = "header_${group.cityId}") {
                        Text(
                            text = group.cityName,
                            modifier = Modifier.padding(top = 6.dp),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    items(group.places, key = SavedPlaceUiModel::id) { place ->
                        PlaceCard(
                            placeId = place.id,
                            name = place.name,
                            description = place.description,
                            categoryText = place.categoryText,
                            imageUrl = place.imageUrl,
                            ratingText = place.ratingText,
                            isSaved = true,
                            onSavedToggle = { onRemove(place.id) },
                            onClick = { onOpenCity(group.cityId) },
                        )
                    }
                }
            }
        }
    }
}
