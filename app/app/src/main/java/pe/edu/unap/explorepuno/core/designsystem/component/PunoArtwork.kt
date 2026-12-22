package pe.edu.unap.explorepuno.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import pe.edu.unap.explorepuno.R

/** Ilustración de la categoría (slug del servidor). Una categoría nueva usa la del lago. */
@DrawableRes
fun artworkFor(categorySlug: String?): Int = when (categorySlug) {
    "turismo-vivencial" -> R.drawable.img_cat_vivencial
    "arqueologia" -> R.drawable.img_cat_arqueologia
    "iglesias-y-arquitectura" -> R.drawable.img_cat_iglesias
    "museos-y-cultura" -> R.drawable.img_cat_museos
    "miradores" -> R.drawable.img_cat_miradores
    "restaurante" -> R.drawable.img_cat_restaurante
    "hospedaje" -> R.drawable.img_cat_hospedaje
    "transporte" -> R.drawable.img_cat_transporte
    "servicio-turistico" -> R.drawable.img_cat_guias
    else -> R.drawable.img_cat_lago
}

/**
 * Ocupa el lugar de la foto mientras no haya una con licencia libre. Es decorativa: no muestra el
 * lugar real, así que TalkBack no la anuncia (RNF-02).
 */
@Composable
fun PlaceArtwork(categorySlug: String?, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(artworkFor(categorySlug)),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Crop,
    )
}

/** Franja con motivos andinos que separa la portada del contenido. */
@Composable
fun AndeanBand(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.img_franja_andina),
        contentDescription = null,
        modifier = modifier.fillMaxWidth().height(24.dp),
        alignment = Alignment.Center,
        contentScale = ContentScale.Crop,
    )
}
