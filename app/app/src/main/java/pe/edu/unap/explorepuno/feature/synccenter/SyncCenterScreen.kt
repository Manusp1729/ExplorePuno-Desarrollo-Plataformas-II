package pe.edu.unap.explorepuno.feature.synccenter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import pe.edu.unap.explorepuno.core.designsystem.component.CacheStatusChip
import pe.edu.unap.explorepuno.core.designsystem.component.ConfirmationDialog
import pe.edu.unap.explorepuno.core.designsystem.component.EmptyState
import pe.edu.unap.explorepuno.core.designsystem.component.InlineError
import pe.edu.unap.explorepuno.core.designsystem.component.OfflineBanner

@Composable
fun SyncCenterRoute(viewModel: SyncCenterViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SyncCenterEffect.ShowSnackbar -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }
    SyncCenterScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onSync = viewModel::syncNow,
        onRequestClearCache = viewModel::requestClearCache,
        onConfirmClearCache = viewModel::confirmClearCache,
        onCancelClearCache = viewModel::cancelClearCache,
        onDismissError = viewModel::dismissError,
    )
}

@Composable
fun SyncCenterScreen(
    uiState: SyncCenterUiState,
    snackbarHostState: SnackbarHostState,
    onSync: () -> Unit,
    onRequestClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
    onCancelClearCache: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.showClearCacheDialog) {
        ConfirmationDialog(
            title = "¿Borrar la caché descargada?",
            message = "Se borrarán los lugares guardados en caché. Tus lugares guardados e itinerarios se conservan en este dispositivo.",
            confirmLabel = "Borrar caché",
            onConfirm = onConfirmClearCache,
            onDismiss = onCancelClearCache,
        )
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (!uiState.isOnline) OfflineBanner()
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item { ConnectionCard(uiState) }
                if (uiState.errorMessage != null) {
                    item { InlineError(uiState.errorMessage, onDismissError) }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCard("Destinos", uiState.cachedCitiesCount.toString(), Modifier.weight(1f))
                        MetricCard("Lugares", uiState.cachedPlacesCount.toString(), Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCard("Guardados", uiState.savedPlacesCount.toString(), Modifier.weight(1f))
                        MetricCard("Pendientes", uiState.pendingLocalChangesCount.toString(), Modifier.weight(1f))
                    }
                }
                item {
                    Button(
                        onClick = onSync,
                        enabled = uiState.isOnline && !uiState.isSyncing,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (uiState.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.padding(end = 10.dp),
                                strokeWidth = 2.dp,
                            )
                        }
                        Text(if (uiState.isSyncing) "Sincronizando…" else "Sincronizar ahora")
                    }
                }
                item {
                    OutlinedButton(
                        onClick = onRequestClearCache,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Borrar la caché descargada")
                    }
                }
                item {
                    Text("Actividad reciente", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                if (uiState.logs.isEmpty()) {
                    item {
                        EmptyState(
                            title = "Sin actividad todavía",
                            message = "Aquí aparecerán las sincronizaciones y los cambios de caché.",
                        )
                    }
                } else {
                    items(uiState.logs, key = SyncLogUiModel::id) { log -> SyncLogCard(log) }
                }
            }
        }
    }
}

@Composable
private fun ConnectionCard(state: SyncCenterUiState) {
    Card {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (state.isOnline) "Con conexión" else "Sin conexión",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text("Última sincronización: ${state.lastSuccessfulSyncText}")
                    if (state.lastFailedSyncText != null) Text("Último intento fallido: ${state.lastFailedSyncText}")
                }
                CacheStatusChip(state.cacheStatus)
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun SyncLogCard(log: SyncLogUiModel) {
    Card {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row {
                Text(log.operation, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                Text(log.statusText)
            }
            Text(log.message, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(log.timeText, style = MaterialTheme.typography.labelSmall)
        }
    }
}
