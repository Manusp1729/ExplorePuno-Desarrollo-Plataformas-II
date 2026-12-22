package pe.edu.unap.explorepuno.core.designsystem.travel

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.edu.unap.explorepuno.R

// Aspecto del Mapa y los Itinerarios (I3): letra de los títulos y formas. Los colores son los del tema de la
// app, así también respetan el modo oscuro y la opción "Colores del teléfono". El tema global no cambia.

/** Alegreya (Huerta Tipográfica, licencia OFL): solo en títulos; el texto sigue con la letra del sistema. */
private val Alegreya = FontFamily(
    Font(R.font.alegreya_medium, FontWeight.Medium),
    Font(R.font.alegreya_bold, FontWeight.Bold),
)

/** Alegreya trae por defecto cifras que suben y bajan de la línea; en fechas se leen mejor las parejas. */
private const val LINING_FIGURES = "lnum"

private val TravelShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun TravelTheme(content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val base = MaterialTheme.typography
    val typography = base.copy(
        headlineMedium = base.headlineMedium.copy(fontFamily = Alegreya, fontFeatureSettings = LINING_FIGURES, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 34.sp),
        headlineSmall = base.headlineSmall.copy(fontFamily = Alegreya, fontFeatureSettings = LINING_FIGURES, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 30.sp),
        titleLarge = base.titleLarge.copy(fontFamily = Alegreya, fontFeatureSettings = LINING_FIGURES, fontWeight = FontWeight.Bold, fontSize = 23.sp, lineHeight = 27.sp),
        titleMedium = base.titleMedium.copy(fontFamily = Alegreya, fontFeatureSettings = LINING_FIGURES, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 23.sp, letterSpacing = 0.sp),
    )
    MaterialTheme(
        // En modo claro las tarjetas son blancas para separarse del fondo.
        colorScheme = if (dark) colors else colors.copy(surfaceContainerLow = colors.surfaceContainerLowest),
        shapes = TravelShapes,
        typography = typography,
        content = content,
    )
}
