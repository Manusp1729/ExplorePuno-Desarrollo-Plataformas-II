package pe.edu.unap.explorepuno.feature.itinerarios

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.edu.unap.explorepuno.R
import pe.edu.unap.explorepuno.core.designsystem.travel.TravelIcon
import pe.edu.unap.explorepuno.core.designsystem.travel.TravelPhoto
import pe.edu.unap.explorepuno.domain.model.Trip

/** Foto de la primera parada que tenga una; si no hay, un fondo liso con el ícono de ruta. */
@Composable
fun TripCover(trip: Trip, modifier: Modifier = Modifier) {
    TravelPhoto(url = trip.coverUrl, description = null, modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            TravelIcon(R.drawable.ic_viaje_ruta, Modifier.size(32.dp), MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
