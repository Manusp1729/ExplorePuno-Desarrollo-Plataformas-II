package pe.edu.unap.explorepuno.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.edu.unap.explorepuno.domain.model.CacheStatus

@Composable
fun SyncStatusBanner(
    cacheStatus: CacheStatus,
    lastSyncText: String?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message = when (cacheStatus) {
        CacheStatus.FRESH -> "Datos listos sin conexión"
        CacheStatus.STALE -> "Los datos guardados pueden estar desactualizados"
        CacheStatus.EXPIRED -> "Hay que actualizar los datos"
        CacheStatus.EMPTY -> "Descarga los datos para usarlos sin conexión"
    }
    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(message, style = MaterialTheme.typography.titleSmall)
                if (lastSyncText != null) {
                    Text(
                        text = "Última sincronización: $lastSyncText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Button(onClick = onRefresh, enabled = !isRefreshing) {
                Text(if (isRefreshing) "Sincronizando" else "Actualizar")
            }
        }
    }
}
