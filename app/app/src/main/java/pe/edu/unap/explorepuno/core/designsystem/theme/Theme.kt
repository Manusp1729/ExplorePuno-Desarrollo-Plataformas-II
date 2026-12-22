package pe.edu.unap.explorepuno.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = OceanBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBFE8E3),
    onPrimaryContainer = Color(0xFF00201F),
    secondary = Sunset,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6DDB0),
    onSecondaryContainer = Color(0xFF3A1F08),
    tertiary = SandDark,
    onTertiary = Color.White,
    tertiaryContainer = Sand,
    onTertiaryContainer = Color(0xFF241C0B),
    background = Cloud,
    onBackground = Ink,
    surface = Cloud,
    onSurface = Ink,
    surfaceVariant = Color(0xFFDCE8E4),
    onSurfaceVariant = Color(0xFF3F4947),
    outline = Color(0xFF6A7775),
    outlineVariant = Color(0xFFBFCCC8),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFEFF7F4),
    surfaceContainer = Color(0xFFE8F2EF),
    surfaceContainerHigh = Color(0xFFE2EEEA),
    surfaceContainerHighest = Color(0xFFDCEAE5),
)

private val DarkColors = darkColorScheme(
    primary = OceanBlueDark,
    onPrimary = Color(0xFF003735),
    primaryContainer = Color(0xFF00504E),
    onPrimaryContainer = Color(0xFFBFE8E3),
    secondary = SunsetDark,
    onSecondary = Color(0xFF5A1B0A),
    secondaryContainer = Color(0xFF6B3A1E),
    onSecondaryContainer = Color(0xFFFFE2C2),
    tertiary = Sand,
    onTertiary = Color(0xFF3A3017),
    tertiaryContainer = SandDark,
    onTertiaryContainer = Sand,
    background = Color(0xFF0E1615),
    onBackground = Color(0xFFDDE5E2),
    surface = Color(0xFF0E1615),
    onSurface = Color(0xFFDDE5E2),
    surfaceVariant = Color(0xFF3F4947),
    onSurfaceVariant = Color(0xFFBFCCC8),
    outline = Color(0xFF899492),
    outlineVariant = Color(0xFF3F4947),
    surfaceContainerLowest = Color(0xFF09100F),
    surfaceContainerLow = Color(0xFF151E1C),
    surfaceContainer = Color(0xFF192321),
    surfaceContainerHigh = Color(0xFF232E2B),
    surfaceContainerHighest = Color(0xFF2E3936),
)

@Composable
fun ExplorePunoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ExplorePunoTypography,
        content = content,
    )
}
