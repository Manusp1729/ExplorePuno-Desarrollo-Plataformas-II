package pe.edu.unap.explorepuno.core.designsystem.travel

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.edu.unap.explorepuno.R

// Aspecto del Mapa y los Itinerarios (I3). Parte de los colores que ya tenía ExplorePuno (verde lago,
// arena y terracota) y se aplica solo a estas pantallas: el tema global de la app no cambia.

private val LightTravelColors = lightColorScheme(
    primary = Color(0xFF006A67),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFE7E4),
    onPrimaryContainer = Color(0xFF00302E),
    secondary = Color(0xFF9C432D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3DDD5),
    onSecondaryContainer = Color(0xFF4A1709),
    tertiary = Color(0xFF6E5420),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF4E7C8),
    onTertiaryContainer = Color(0xFF3A2C0C),
    background = Color(0xFFF5FBF9),
    onBackground = Color(0xFF17201F),
    surface = Color(0xFFF5FBF9),
    onSurface = Color(0xFF17201F),
    surfaceVariant = Color(0xFFE1EAE8),
    onSurfaceVariant = Color(0xFF45524F),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFEDF4F2),
    surfaceContainerHigh = Color(0xFFE6EEEC),
    surfaceContainerHighest = Color(0xFFDFE8E6),
    outline = Color(0xFF6D7A77),
    outlineVariant = Color(0xFFCAD5D2),
)

private val DarkTravelColors = darkColorScheme(
    primary = Color(0xFF80D5D0),
    onPrimary = Color(0xFF003735),
    primaryContainer = Color(0xFF0B4F4C),
    onPrimaryContainer = Color(0xFFCFE7E4),
    secondary = Color(0xFFFFB5A1),
    onSecondary = Color(0xFF5B1A0A),
    secondaryContainer = Color(0xFF733021),
    onSecondaryContainer = Color(0xFFFFDBD1),
    tertiary = Color(0xFFE2C68A),
    onTertiary = Color(0xFF3D2E05),
    tertiaryContainer = Color(0xFF4A3D1E),
    onTertiaryContainer = Color(0xFFF4E7C8),
    background = Color(0xFF101716),
    onBackground = Color(0xFFDDE5E3),
    surface = Color(0xFF101716),
    onSurface = Color(0xFFDDE5E3),
    surfaceVariant = Color(0xFF3B4745),
    onSurfaceVariant = Color(0xFFBAC7C4),
    surfaceContainerLowest = Color(0xFF0B1110),
    surfaceContainerLow = Color(0xFF1A2221),
    surfaceContainer = Color(0xFF1D2625),
    surfaceContainerHigh = Color(0xFF27312F),
    surfaceContainerHighest = Color(0xFF323C3A),
    outline = Color(0xFF85928F),
    outlineVariant = Color(0xFF3B4745),
)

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
    // Sigue el modo claro u oscuro que ya decidió la app (Ajustes), sin leer otra vez la preferencia.
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val base = MaterialTheme.typography
    val typography = base.copy(
        headlineMedium = base.headlineMedium.copy(fontFamily = Alegreya, fontFeatureSettings = LINING_FIGURES, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 34.sp),
        headlineSmall = base.headlineSmall.copy(fontFamily = Alegreya, fontFeatureSettings = LINING_FIGURES, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 30.sp),
        titleLarge = base.titleLarge.copy(fontFamily = Alegreya, fontFeatureSettings = LINING_FIGURES, fontWeight = FontWeight.Bold, fontSize = 23.sp, lineHeight = 27.sp),
        titleMedium = base.titleMedium.copy(fontFamily = Alegreya, fontFeatureSettings = LINING_FIGURES, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 23.sp, letterSpacing = 0.sp),
    )
    MaterialTheme(
        colorScheme = if (dark) DarkTravelColors else LightTravelColors,
        shapes = TravelShapes,
        typography = typography,
        content = content,
    )
}
