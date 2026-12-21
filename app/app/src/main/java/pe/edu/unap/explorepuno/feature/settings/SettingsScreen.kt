package pe.edu.unap.explorepuno.feature.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.edu.unap.explorepuno.core.designsystem.component.ConfirmationDialog
import pe.edu.unap.explorepuno.core.designsystem.component.InlineError

@Composable
fun SettingsRoute(viewModel: SettingsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SettingsEffect.ShowSnackbar -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }
    SettingsScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onDarkModeChanged = viewModel::setDarkMode,
        onDynamicColorChanged = viewModel::setDynamicColor,
        onAutoSyncChanged = viewModel::setAutoSync,
        onCacheExpirationChanged = viewModel::setCacheExpiration,
        onClearCache = viewModel::clearDownloadedCache,
        onRequestReset = viewModel::requestReset,
        onConfirmReset = viewModel::confirmReset,
        onCancelReset = viewModel::cancelReset,
        onDismissError = viewModel::dismissError,
    )
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    snackbarHostState: SnackbarHostState,
    onDarkModeChanged: (Boolean) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onAutoSyncChanged: (Boolean) -> Unit,
    onCacheExpirationChanged: (Long) -> Unit,
    onClearCache: () -> Unit,
    onRequestReset: () -> Unit,
    onConfirmReset: () -> Unit,
    onCancelReset: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.showResetDialog) {
        ConfirmationDialog(
            title = "¿Restablecer los datos de muestra?",
            message = "Los lugares guardados, itinerarios, historial y caché se reemplazarán por los datos de muestra originales. Se conservan el tema y las preferencias de caché.",
            confirmLabel = "Restablecer",
            onConfirm = onConfirmReset,
            onDismiss = onCancelReset,
        )
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (uiState.isWorking) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (uiState.errorMessage != null) {
                item { InlineError(uiState.errorMessage, onDismissError) }
            }
            item {
                SettingsSection("Apariencia") {
                    ToggleRow("Modo oscuro", "Usa los colores oscuros de ExplorePuno", uiState.darkModeEnabled, onDarkModeChanged)
                    ToggleRow("Color dinámico", "Usa los colores del dispositivo en Android 12 o superior", uiState.dynamicColorEnabled, onDynamicColorChanged)
                }
            }
            item {
                SettingsSection("Sin conexión y sincronización") {
                    ToggleRow("Sincronizar al abrir", "Actualiza la caché vencida al abrir la app con conexión", uiState.autoSyncEnabled, onAutoSyncChanged)
                    Text("Vigencia de la caché", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CacheExpirationOption.entries.forEach { option ->
                            FilterChip(
                                selected = uiState.cacheExpirationMillis == option.millis,
                                onClick = { onCacheExpirationChanged(option.millis) },
                                label = { Text(option.label) },
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onClearCache,
                        enabled = !uiState.isWorking,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Borrar la caché descargada") }
                }
            }
            item {
                SettingsSection("Datos de muestra") {
                    Text(
                        "Restaura los lugares de muestra originales para empezar una demostración desde cero.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onRequestReset,
                        enabled = !uiState.isWorking,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Restablecer datos de muestra") }
                }
            }
            item {
                SettingsSection("Acerca de") {
                    Text("ExplorePuno")
                    Text("Grupo 9 · Desarrollo Basado en Plataformas II · Versión 1.0.0")
                    Text(
                        "Basada en RoamReady-Android (licencia MIT). Los datos viven en el servidor; la app guarda solo una caché local.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
