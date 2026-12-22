package pe.edu.unap.explorepuno.core.navegacion

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign

/** Barra inferior con las cinco pestañas (RNF-01). */
@Composable
fun BarraNavegacion(
    /** null en pantallas internas (ficha, itinerario…): ninguna pestaña queda marcada. */
    pestanaActual: Pestana?,
    alElegir: (Pestana) -> Unit,
) {
    NavigationBar {
        pestanas.forEach { pestana ->
            NavigationBarItem(
                selected = pestana == pestanaActual,
                onClick = { alElegir(pestana) },
                // El ícono es decorativo: el lector de pantalla lee solo la etiqueta.
                icon = {
                    Text(
                        text = pestana.icono,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.clearAndSetSemantics { },
                    )
                },
                label = { Text(pestana.titulo) },
            )
        }
    }
}

/** Barra superior con el título de la pantalla y, en pantallas internas, el botón para volver. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(titulo: String, puedeVolver: Boolean, alVolver: () -> Unit) {
    TopAppBar(
        title = { Text(titulo, fontWeight = FontWeight.SemiBold) },
        navigationIcon = {
            if (puedeVolver) {
                IconButton(onClick = alVolver, modifier = Modifier.semantics { contentDescription = "Volver" }) {
                    Text("‹")
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
    )
}
