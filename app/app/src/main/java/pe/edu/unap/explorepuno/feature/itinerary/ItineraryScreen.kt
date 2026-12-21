package pe.edu.unap.explorepuno.feature.itinerary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.core.designsystem.component.EmptyState
import pe.edu.unap.explorepuno.core.designsystem.component.InlineError
import pe.edu.unap.explorepuno.core.designsystem.component.LoadingState
import pe.edu.unap.explorepuno.core.designsystem.component.OfflineBanner

@Composable
fun ItineraryRoute(viewModel: ItineraryViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ItineraryScreen(
        uiState = uiState,
        onTitleChanged = viewModel::onTitleChanged,
        onCitySelected = viewModel::onCitySelected,
        onCreate = viewModel::create,
        onAddPlace = viewModel::addPlace,
        onRemovePlace = viewModel::removePlace,
        onVisitedChanged = viewModel::markVisited,
        onDismissError = viewModel::dismissError,
    )
}

@Composable
fun ItineraryScreen(
    uiState: ItineraryUiState,
    onTitleChanged: (String) -> Unit,
    onCitySelected: (String) -> Unit,
    onCreate: () -> Unit,
    onAddPlace: (String, String) -> Unit,
    onRemovePlace: (String, String) -> Unit,
    onVisitedChanged: (String, String, Boolean) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (!uiState.isOnline) OfflineBanner()
        if (uiState.isLoading) {
            LoadingState(message = "Cargando itinerarios…")
            return@Column
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                CreateItineraryCard(
                    uiState = uiState,
                    onTitleChanged = onTitleChanged,
                    onCitySelected = onCitySelected,
                    onCreate = onCreate,
                )
            }
            if (uiState.errorMessage != null) {
                item { InlineError(uiState.errorMessage, onDismissError) }
            }
            if (uiState.itineraries.isEmpty()) {
                item {
                    EmptyState(
                        title = "Todavía no planeaste viajes",
                        message = "Crea un viaje y luego agrega los lugares que guardaste.",
                    )
                }
            } else {
                items(uiState.itineraries, key = ItineraryUiModel::id) { itinerary ->
                    ItineraryCard(
                        itinerary = itinerary,
                        onAddPlace = { placeId -> onAddPlace(itinerary.id, placeId) },
                        onRemovePlace = { placeId -> onRemovePlace(itinerary.id, placeId) },
                        onVisitedChanged = { placeId, visited ->
                            onVisitedChanged(itinerary.id, placeId, visited)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateItineraryCard(
    uiState: ItineraryUiState,
    onTitleChanged: (String) -> Unit,
    onCitySelected: (String) -> Unit,
    onCreate: () -> Unit,
) {
    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Planea un viaje nuevo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = uiState.tripTitle,
                onValueChange = onTitleChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Título del viaje") },
                singleLine = true,
            )
            if (uiState.cityOptions.isEmpty()) {
                Text(
                    "Guarda al menos un lugar antes de crear un itinerario.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text("Elige una ciudad", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.cityOptions, key = ItineraryCityOptionUiModel::cityId) { option ->
                        FilterChip(
                            selected = uiState.selectedCityId == option.cityId,
                            onClick = { onCitySelected(option.cityId) },
                            label = { Text(option.cityName) },
                        )
                    }
                }
            }
            Button(
                onClick = onCreate,
                enabled = uiState.tripTitle.isNotBlank() && uiState.selectedCityId != null,
            ) {
                Text("Crear itinerario")
            }
        }
    }
}

@Composable
private fun ItineraryCard(
    itinerary: ItineraryUiModel,
    onAddPlace: (String) -> Unit,
    onRemovePlace: (String) -> Unit,
    onVisitedChanged: (String, Boolean) -> Unit,
) {
    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(itinerary.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "${itinerary.cityName} · ${itinerary.visitedCount}/${itinerary.places.size} visitados",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (itinerary.places.isEmpty()) {
                Text("Agrega abajo un lugar guardado para empezar a planear.")
            }
            itinerary.places.forEach { place ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = place.isVisited,
                        onCheckedChange = { onVisitedChanged(place.id, it) },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(place.name, fontWeight = FontWeight.SemiBold)
                        Text(place.categoryText, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { onRemovePlace(place.id) }) { Text("Quitar") }
                }
            }
            if (itinerary.availablePlaces.isNotEmpty()) {
                Text("Agrega lugares guardados", style = MaterialTheme.typography.titleSmall)
                itinerary.availablePlaces.forEach { place ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(place.name, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onAddPlace(place.id) }) { Text("Agregar") }
                    }
                }
            } else if (itinerary.places.isNotEmpty()) {
                Text("Todos tus lugares guardados de esta ciudad ya están en el viaje.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
