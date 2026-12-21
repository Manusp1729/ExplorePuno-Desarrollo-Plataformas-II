package pe.edu.unap.explorepuno.core.designsystem.component

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.edu.unap.explorepuno.domain.model.CacheStatus

@Composable
fun CacheStatusChip(
    status: CacheStatus,
    modifier: Modifier = Modifier,
) {
    val label = when (status) {
        CacheStatus.FRESH -> "Al día"
        CacheStatus.STALE -> "Por actualizar"
        CacheStatus.EXPIRED -> "Vencida"
        CacheStatus.EMPTY -> "Sin descargar"
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = when (status) {
            CacheStatus.FRESH -> MaterialTheme.colorScheme.primaryContainer
            CacheStatus.STALE -> MaterialTheme.colorScheme.tertiaryContainer
            CacheStatus.EXPIRED -> MaterialTheme.colorScheme.errorContainer
            CacheStatus.EMPTY -> MaterialTheme.colorScheme.surfaceVariant
        },
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
