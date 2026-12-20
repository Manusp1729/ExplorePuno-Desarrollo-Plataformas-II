package co.bitfuse.roamready.core.designsystem.component

import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextAlign
import co.bitfuse.roamready.core.navigation.RoamReadyDestination
import co.bitfuse.roamready.core.navigation.TopLevelDestination

@Composable
fun RoamReadyBottomBar(
    destinations: List<TopLevelDestination>,
    currentDestination: RoamReadyDestination,
    onDestinationSelected: (RoamReadyDestination) -> Unit,
) {
    NavigationBar {
        destinations.forEach { item ->
            val selected = item.destination.route == currentDestination.route
            NavigationBarItem(
                selected = selected,
                onClick = { onDestinationSelected(item.destination) },
                icon = { Text(text = item.iconText, textAlign = TextAlign.Center) },
                label = { Text(text = item.destination.title) },
                colors = NavigationBarItemDefaults.colors(),
            )
        }
    }
}
