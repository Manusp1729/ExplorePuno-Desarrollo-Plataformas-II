package pe.edu.unap.explorepuno.feature.administracion

import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.AdminCategory
import pe.edu.unap.explorepuno.domain.model.AdminPlace
import pe.edu.unap.explorepuno.domain.model.PlaceStatus
import pe.edu.unap.explorepuno.domain.model.PlaceType
import pe.edu.unap.explorepuno.core.designsystem.component.FormErrorBanner
import pe.edu.unap.explorepuno.core.designsystem.component.FormTextField
// Pestaña Catálogo: categorías y estado de publicación de los lugares.
@Composable
internal fun CatalogTab(viewModel: AdminCatalogViewModel = hiltViewModel()) {
    val places by viewModel.items.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val busyId by viewModel.busyId.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()

    TabBody(viewModel) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("Categorías", Modifier.weight(1f))
                    TextButton(onClick = viewModel::openForm, modifier = Modifier.testTag("admin_nueva_categoria")) {
                        Text("Nueva")
                    }
                }
            }
            when (val state = categories) {
                is UiState.Success -> items(state.data, key = { "c${it.id}" }) { category ->
                    CategoryRow(category, busy = busyId == -category.id, onToggle = { viewModel.toggleCategory(category) })
                }
                else -> item { UiStateContent(state, onRetry = viewModel::loadCategories) {} }
            }
            item { SectionTitle("Lugares", Modifier.padding(top = 8.dp)) }
            when (val state = places) {
                is UiState.Success -> items(state.data, key = { "l${it.id}" }) { place ->
                    PlaceRow(place, busy = busyId == place.id, onToggle = { viewModel.togglePublished(place) })
                }
                else -> item { UiStateContent(state, onRetry = viewModel::load) {} }
            }
        }
    }

    form?.let { current ->
        AlertDialog(
            onDismissRequest = viewModel::dismissForm,
            title = { Text("Nueva categoría") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormTextField(
                        value = current.name,
                        onValueChange = viewModel::onNameChange,
                        label = "Nombre",
                        error = null,
                        testTag = "admin_nombre_categoria",
                        imeAction = ImeAction.Done,
                        onImeAction = viewModel::createCategory,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlaceType.entries.forEach { type ->
                            FilterChip(
                                selected = current.type == type,
                                onClick = { viewModel.onTypeChange(type) },
                                label = { Text(type.label) },
                            )
                        }
                    }
                    current.error?.let { FormErrorBanner(it) }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::createCategory, modifier = Modifier.testTag("admin_crear_categoria")) {
                    Text("Crear")
                }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissForm) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun CategoryRow(category: AdminCategory, busy: Boolean, onToggle: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_categoria_${category.id}"),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(category.name)
            Text(category.type.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = category.isActive, onCheckedChange = { onToggle() }, enabled = !busy)
    }
}

@Composable
private fun PlaceRow(place: AdminPlace, busy: Boolean, onToggle: () -> Unit) {
    AdminCard(testTag = "admin_lugar_${place.id}") {
        Text(place.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            "${place.type.label} · ${place.categoryName}${if (place.isDemo) " · demo" else ""}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                place.status.label,
                fontWeight = FontWeight.Bold,
                color = if (place.status == PlaceStatus.PUBLICADO) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = onToggle, enabled = !busy) {
                Text(if (place.status == PlaceStatus.PUBLICADO) "Ocultar" else "Publicar")
            }
        }
    }
}

// ---------------------------------------------------------------- Piezas comunes
