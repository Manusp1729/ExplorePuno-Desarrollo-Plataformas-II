package pe.edu.unap.explorepuno.core.designsystem.component

import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import pe.edu.unap.explorepuno.core.navigation.RoamReadyDestination
import pe.edu.unap.explorepuno.core.navigation.TopLevelDestination

@Composable
fun RoamReadyBottomBar(
    destinations: List<TopLevelDestination>,
    /** null en pantallas que no son pestañas (detalle, ajustes...): ninguna queda marcada. */
    currentDestination: RoamReadyDestination?,
    onDestinationSelected: (RoamReadyDestination) -> Unit,
) {
    NavigationBar {
        destinations.forEach { item ->
            val selected = item.destination.route == currentDestination?.route
            NavigationBarItem(
                selected = selected,
                onClick = { onDestinationSelected(item.destination) },
                // El ícono es decorativo: el lector de pantalla lee solo la etiqueta.
                icon = {
                    Text(
                        text = item.iconText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.clearAndSetSemantics { },
                    )
                },
                label = { Text(text = item.destination.title) },
                colors = NavigationBarItemDefaults.colors(),
            )
        }
    }
}
