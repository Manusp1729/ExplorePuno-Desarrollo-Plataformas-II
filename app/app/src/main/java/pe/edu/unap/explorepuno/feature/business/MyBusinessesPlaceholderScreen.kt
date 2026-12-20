package pe.edu.unap.explorepuno.feature.business

import androidx.compose.runtime.Composable
import pe.edu.unap.explorepuno.core.designsystem.component.FoundationPlaceholder

/** Mis negocios, lista para I2 (Manuel) según el boceto P-06. Solo se muestra al RESPONSABLE. */
@Composable
fun MyBusinessesRoute() {
    FoundationPlaceholder(
        title = "Mis negocios",
        description = "Aquí verás los negocios que tienes asignados y podrás enviar cambios para su aprobación.",
    )
}
