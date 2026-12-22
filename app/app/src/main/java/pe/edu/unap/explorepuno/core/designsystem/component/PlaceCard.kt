package pe.edu.unap.explorepuno.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import pe.edu.unap.explorepuno.domain.model.CatalogPlace
@Composable
fun CatalogPlaceCard(place: CatalogPlace, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lugar_${place.id}")
            .clickable(onClickLabel = "Abrir ficha", onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer),
        ) {
            // La ilustración queda debajo: se ve si no hay foto o si la foto no carga (sin red).
            PlaceArtwork(categorySlug = place.category?.slug, modifier = Modifier.fillMaxWidth().height(170.dp))
            if (place.mainImageUrl != null) {
                AsyncImage(
                    model = place.mainImageUrl,
                    contentDescription = "Foto de ${place.name}",
                    modifier = Modifier.fillMaxWidth().height(170.dp),
                    contentScale = ContentScale.Crop,
                )
            }
        }
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                place.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOfNotNull(place.type.label, place.category?.name, place.district).joinToString(" · "),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    ratingText(place.rating, place.reviewCount),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.semantics { contentDescription = ratingDescription(place.rating, place.reviewCount) },
                )
                if (place.isDemo) DemoLabel()
            }
        }
    }
}

/** Los datos de demostración deben verse como tales (guía: datos demo identificados). */
@Composable
fun DemoLabel() {
    Text(
        "Dato de demostración",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.tertiary,
    )
}

fun ratingText(rating: Double?, count: Int): String =
    if (rating == null || count == 0) "Sin reseñas aún" else "★ %.1f (%d)".format(java.util.Locale.ROOT, rating, count)

fun ratingDescription(rating: Double?, count: Int): String =
    if (rating == null || count == 0) "Sin reseñas aún" else "Calificación %.1f de 5, %d %s".format(java.util.Locale.ROOT, rating, count, if (count == 1) "reseña" else "reseñas")
