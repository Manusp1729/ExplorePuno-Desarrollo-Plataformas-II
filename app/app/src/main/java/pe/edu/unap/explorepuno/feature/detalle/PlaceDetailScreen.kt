package pe.edu.unap.explorepuno.feature.detalle

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import pe.edu.unap.explorepuno.core.designsystem.component.PlaceArtwork
import pe.edu.unap.explorepuno.core.designsystem.component.UiStateContent
import pe.edu.unap.explorepuno.domain.model.CatalogPlaceDetail
import pe.edu.unap.explorepuno.domain.model.PlaceImage
import pe.edu.unap.explorepuno.core.designsystem.component.DemoLabel
import pe.edu.unap.explorepuno.core.designsystem.component.ratingDescription
import pe.edu.unap.explorepuno.core.designsystem.component.ratingText
import pe.edu.unap.explorepuno.feature.favoritos.FavoriteToggleViewModel
import pe.edu.unap.explorepuno.feature.resenas.DeleteReviewDialog
import pe.edu.unap.explorepuno.feature.resenas.PlaceReviewsViewModel
import pe.edu.unap.explorepuno.feature.resenas.ReviewFormDialog
import pe.edu.unap.explorepuno.feature.resenas.ReviewsSection
import pe.edu.unap.explorepuno.feature.itinerarios.AddToTripSheet
import pe.edu.unap.explorepuno.feature.itinerarios.AddToTripViewModel

@Composable
fun PlaceDetailRoute(
    onOpenLogin: () -> Unit,
    onShowOnMap: (Int) -> Unit,
    viewModel: PlaceDetailViewModel = hiltViewModel(),
    addToTrip: AddToTripViewModel = hiltViewModel(),
    reviews: PlaceReviewsViewModel = hiltViewModel(),
    favorites: FavoriteToggleViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSignedIn by viewModel.isSignedIn.collectAsStateWithLifecycle()
    val tripState by addToTrip.uiState.collectAsStateWithLifecycle()
    val reviewState by reviews.uiState.collectAsStateWithLifecycle()
    val favoriteState by favorites.uiState.collectAsStateWithLifecycle()
    // Las reseñas se piden aparte: al reintentar se recargan junto con la ficha.
    val retry = {
        viewModel.load()
        reviews.load()
    }
    UiStateContent(state = uiState, onRetry = retry, loadingMessage = "Abriendo la ficha…") { place ->
        PlaceDetailContent(
            place = place,
            onShowOnMap = { onShowOnMap(place.summary.id) },
            actions = {
                // I3: agregar a un itinerario. I4: favorito. Sin sesión se invita a entrar.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isSignedIn) {
                        val isFavorite = place.summary.id in favoriteState.favoriteIds
                        OutlinedButton(
                            onClick = { favorites.toggle(place.summary.id) },
                            enabled = favoriteState.pendingId == null,
                            modifier = Modifier
                                .testTag("ficha_favorito")
                                .semantics { stateDescription = if (isFavorite) "En favoritos" else "No está en favoritos" },
                        ) {
                            Text(if (isFavorite) "★ En favoritos" else "☆ Guardar en favoritos")
                        }
                        Button(onClick = addToTrip::open, modifier = Modifier.testTag("ficha_agregar_itinerario")) {
                            Text("Agregar a itinerario")
                        }
                    } else {
                        OutlinedButton(onClick = onOpenLogin) { Text("Inicia sesión para guardar este lugar") }
                    }
                }
                favoriteState.error?.let { error ->
                    Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
                tripState.message?.let { message ->
                    Text(
                        message,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            },
            extra = {
                ReviewsSection(
                    state = reviewState,
                    onRetry = reviews::load,
                    onLoadMore = reviews::loadMore,
                    onOrder = reviews::onOrder,
                    onStars = reviews::onStars,
                    onWrite = reviews::openForm,
                    onDelete = reviews::askDelete,
                    onOpenLogin = onOpenLogin,
                    onClearMessage = reviews::clearMessage,
                )
            },
        )
        reviewState.form?.let { form ->
            ReviewFormDialog(
                form = form,
                onRating = reviews::onRating,
                onComment = reviews::onComment,
                onSubmit = reviews::submit,
                onDismiss = reviews::dismissForm,
            )
        }
        if (reviewState.confirmDelete) DeleteReviewDialog(onConfirm = reviews::delete, onDismiss = reviews::dismissDelete)
        AddToTripSheet(viewModel = addToTrip, place = place.summary, onOpenLogin = onOpenLogin)
    }
}

/**
 * Ficha del lugar. [actions] va debajo de la calificación (itinerario, favorito) y [extra] al final
 * (reseñas): así cada integrante agrega lo suyo sin tocar el resto de la ficha.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaceDetailContent(
    place: CatalogPlaceDetail,
    modifier: Modifier = Modifier,
    onShowOnMap: () -> Unit = {},
    actions: @Composable () -> Unit = {},
    extra: @Composable () -> Unit = {},
) {
    val summary = place.summary
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("ficha_${summary.id}"),
    ) {
        ImageGallery(images = place.images, placeName = summary.name, categorySlug = summary.category?.slug)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                summary.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                listOfNotNull(summary.type.label, summary.category?.name, summary.district).joinToString(" · "),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    ratingText(summary.rating, summary.reviewCount),
                    modifier = Modifier.semantics {
                        this.contentDescription = ratingDescription(summary.rating, summary.reviewCount)
                    },
                )
                if (summary.isDemo) DemoLabel()
            }
            actions()
            if (place.description.isNotBlank()) Text(place.description)

            place.recommendations?.let { Section("Recomendaciones", it) }

            HorizontalDivider()
            InfoRow("Horario", place.schedule)
            InfoRow("Dirección", place.address)
            InfoRow("Precio referencial", place.referencePrice)
            InfoRow("Teléfono", place.phone)
            InfoRow("Sitio web", place.website)
            ContactButtons(
                phone = place.phone,
                website = place.website,
                location = summary.latitude?.let { lat -> summary.longitude?.let { lon -> lat to lon } },
                onShowOnMap = onShowOnMap,
            )

            place.source?.let {
                Text(
                    "Fuente: $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            extra()
        }
    }
}

@Composable
private fun ImageGallery(images: List<PlaceImage>, placeName: String, categorySlug: String?) {
    if (images.isEmpty()) {
        PlaceArtwork(categorySlug = categorySlug, modifier = Modifier.fillMaxWidth().height(220.dp))
        return
    }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(images, key = { it.url }) { image ->
            Column(modifier = if (images.size == 1) Modifier.fillParentMaxWidth() else Modifier.width(280.dp)) {
                // La ilustración queda debajo por si la foto no carga (sin red).
                Box(modifier = Modifier.fillMaxWidth().height(200.dp).clip(MaterialTheme.shapes.large)) {
                    PlaceArtwork(categorySlug = categorySlug, modifier = Modifier.fillMaxSize())
                    AsyncImage(
                        model = image.url,
                        contentDescription = image.description.ifBlank { "Foto de $placeName" },
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
                image.credit?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    Text(body)
}

@Composable
private fun InfoRow(label: String, value: String?) {
    if (value == null) return
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value)
    }
}

/**
 * Llamar y abrir la web con las apps del teléfono (si no hay app para eso, no pasa nada).
 * «Ver ubicación» abre el mapa de ExplorePuno centrado en el lugar ([onShowOnMap]); «Cómo llegar» es
 * la opción secundaria que pide la ruta a la app de mapas del teléfono. La ubicación del usuario no se usa aquí.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContactButtons(phone: String?, website: String?, location: Pair<Double, Double>?, onShowOnMap: () -> Unit) {
    if (phone == null && website == null && location == null) return
    val context = LocalContext.current
    fun open(uri: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            // Sin app de teléfono o navegador (por ejemplo en algunos emuladores).
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (phone != null) {
            OutlinedButton(onClick = { open("tel:${phone.filter { it.isDigit() || it == '+' }}") }) { Text("Llamar") }
        }
        if (website != null) {
            OutlinedButton(onClick = { open(website) }) { Text("Sitio web") }
        }
        if (location != null) {
            val (lat, lon) = location
            OutlinedButton(onClick = onShowOnMap, modifier = Modifier.testTag("ficha_ver_ubicacion")) { Text("Ver ubicación") }
            TextButton(
                onClick = { open("https://www.google.com/maps/dir/?api=1&destination=$lat,$lon") },
                modifier = Modifier
                    .testTag("ficha_como_llegar")
                    .semantics { contentDescription = "Cómo llegar, abre la app de mapas del teléfono" },
            ) { Text("Cómo llegar ↗") }
        }
    }
}
