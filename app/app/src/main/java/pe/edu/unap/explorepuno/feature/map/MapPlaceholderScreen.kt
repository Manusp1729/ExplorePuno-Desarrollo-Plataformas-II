package pe.edu.unap.explorepuno.feature.map

import androidx.compose.runtime.Composable
import pe.edu.unap.explorepuno.core.designsystem.component.FoundationPlaceholder

/** Pestaña Mapa lista para I3 (Jonatan): aquí va el mapa con osmdroid según el boceto P-07. */
@Composable
fun MapRoute() {
    FoundationPlaceholder(
        title = "Mapa",
        description = "Aquí verás los atractivos y negocios de Puno en el mapa, con tu ubicación si das permiso.",
    )
}
