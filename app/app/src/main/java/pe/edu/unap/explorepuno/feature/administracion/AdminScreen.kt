package pe.edu.unap.explorepuno.feature.administracion

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
private enum class AdminTab(val label: String) {
    USERS("Usuarios"),
    REVIEWS("Reseñas"),
    REQUESTS("Solicitudes"),
    CATALOG("Catálogo"),
}

/** Panel de administración (módulo 8, RF-14). Se llega desde Perfil solo con rol ADMIN. */
@Composable
fun AdminRoute() {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = selected, edgePadding = 8.dp) {
            AdminTab.entries.forEachIndexed { index, tab ->
                Tab(
                    selected = selected == index,
                    onClick = { selected = index },
                    text = { Text(tab.label) },
                    modifier = Modifier.testTag("admin_pestana_${tab.name.lowercase()}"),
                )
            }
        }
        when (AdminTab.entries[selected]) {
            AdminTab.USERS -> UsersTab()
            AdminTab.REVIEWS -> ReviewsTab()
            AdminTab.REQUESTS -> RequestsTab()
            AdminTab.CATALOG -> CatalogTab()
        }
    }
}

// ---------------------------------------------------------------- Usuarios
