package pe.edu.unap.explorepuno.core.designsystem.travel

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import pe.edu.unap.explorepuno.BuildConfig
import pe.edu.unap.explorepuno.domain.model.CatalogPlace

/** Ícono decorativo: el texto de al lado ya dice lo mismo, así que el lector de pantalla lo salta. */
@Composable
fun TravelIcon(@DrawableRes icon: Int, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Icon(painter = painterResource(icon), contentDescription = null, modifier = modifier, tint = tint)
}

/**
 * Foto de un lugar. Debajo queda siempre el fondo con el ícono de su categoría: es lo que se ve
 * mientras carga, sin internet o cuando el lugar no tiene foto.
 */
@Composable
fun PlacePhoto(place: CatalogPlace, modifier: Modifier = Modifier, iconSize: Dp = 32.dp) {
    val style = place.categoryStyle
    // En modo oscuro el color de la categoría se aclara: tal cual, el ícono casi no se distingue del fondo.
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val tint = if (dark) lerp(style.color, Color.White, 0.5f) else style.color
    TravelPhoto(url = place.mainImageUrl, description = "Foto de ${place.name}", modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize().background(style.color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            TravelIcon(style.icon, modifier = Modifier.size(iconSize), tint = tint)
        }
    }
}

@Composable
fun TravelPhoto(url: String?, description: String?, modifier: Modifier = Modifier, placeholder: @Composable () -> Unit) {
    Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        placeholder()
        if (url != null) {
            AsyncImage(
                // Wikimedia pide que cada app se identifique al descargar una foto.
                model = ImageRequest.Builder(LocalContext.current)
                    .data(url)
                    .addHeader("User-Agent", "ExplorePuno/${BuildConfig.VERSION_NAME} (Android; Coil)")
                    .crossfade(true)
                    .build(),
                contentDescription = description,
                // Ocupa lo que mide la tarjeta: con fillMaxSize, el alto propio de la foto la estiraría.
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

/** Franja de rombos escalonados, inspirada en los bordes de los tejidos del Altiplano. Es decorativa. */
@Composable
fun TextileBand(modifier: Modifier = Modifier, height: Dp = 12.dp) {
    val colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.tertiary)
    Canvas(modifier = modifier.height(height).clipToBounds()) {
        val cell = size.height / 5
        val step = cell * 6
        // Se centra: los rombos cortados en los bordes quedan iguales a ambos lados.
        val count = (size.width / step).toInt() + 2
        val start = (size.width - (count - 1) * step) / 2
        repeat(count) { index ->
            val center = start + index * step
            val color = colors[index % colors.size]
            listOf(1, 3, 5, 3, 1).forEachIndexed { row, cells ->
                drawRect(color, Offset(center - cells * cell / 2, row * cell), Size(cells * cell, cell))
            }
            drawRect(Color.White.copy(alpha = 0.85f), Offset(center - cell / 2, 2 * cell), Size(cell, cell))
        }
    }
}

/** Estado vacío o de invitación: ícono, qué pasa y qué se puede hacer. */
@Composable
fun TravelMessage(
    @DrawableRes icon: Int,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
            TravelIcon(icon, Modifier.padding(20.dp).size(36.dp), MaterialTheme.colorScheme.onPrimaryContainer)
        }
        TextileBand(modifier = Modifier.width(120.dp), height = 10.dp)
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (actionLabel != null) Button(onClick = onAction) { Text(actionLabel) }
        if (secondaryLabel != null) OutlinedButton(onClick = onSecondary) { Text(secondaryLabel) }
    }
}

/** Categoría con su ícono y su color, por ejemplo "Arqueología". */
@Composable
fun CategoryLabel(place: CatalogPlace, modifier: Modifier = Modifier) {
    val style = place.categoryStyle
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TravelIcon(style.icon, Modifier.size(16.dp), MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            place.category?.name ?: place.type.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}
