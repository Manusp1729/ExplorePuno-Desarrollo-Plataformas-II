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
            title = "Reset RoamReady demo?",
            message = "Saved places, itineraries, sync history, and cached content will be replaced with the original demo data. Theme and cache preferences will stay.",
            confirmLabel = "Reset demo",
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
                SettingsSection("Appearance") {
                    ToggleRow("Dark mode", "Use the dark RoamReady color scheme", uiState.darkModeEnabled, onDarkModeChanged)
                    ToggleRow("Dynamic color", "Use device colors on Android 12+", uiState.dynamicColorEnabled, onDynamicColorChanged)
                }
            }
            item {
                SettingsSection("Offline and sync") {
                    ToggleRow("Auto sync", "Refresh stale cache when the app starts online", uiState.autoSyncEnabled, onAutoSyncChanged)
                    Text("Cache expiration", style = MaterialTheme.typography.titleSmall)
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
                    ) { Text("Clear downloaded cache") }
                }
            }
            item {
                SettingsSection("Demo controls") {
                    Text(
                        "Restore the original three cities and nine places for a clean portfolio walkthrough.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onRequestReset,
                        enabled = !uiState.isWorking,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Reset demo data") }
                }
            }
            item {
                SettingsSection("About") {
                    Text("RoamReady")
                    Text("Offline-first Android architecture showcase · Version 1.0.0")
                    Text(
                        "Room is the source of truth. Remote responses are cached before the UI can observe them.",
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
