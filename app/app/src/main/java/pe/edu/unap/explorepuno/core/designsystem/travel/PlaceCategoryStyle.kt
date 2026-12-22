package pe.edu.unap.explorepuno.core.designsystem.travel

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import pe.edu.unap.explorepuno.R
import pe.edu.unap.explorepuno.domain.model.CatalogPlace
import pe.edu.unap.explorepuno.domain.model.PlaceType

/** Ícono y color de una categoría. El color es del marcador; el ícono blanco encima tiene contraste de 4,5:1 o más. */
data class PlaceCategoryStyle(@param:DrawableRes val icon: Int, val color: Color)

private val Clay = Color(0xFF9C432D)

/** Los negocios comparten el terracota y se distinguen por el ícono; cada tipo de atractivo tiene su tono. */
fun placeCategoryStyle(slug: String?, type: PlaceType): PlaceCategoryStyle = when (slug) {
    "naturaleza-y-lago" -> PlaceCategoryStyle(R.drawable.ic_viaje_lago, Color(0xFF2B6C8A))
    "arqueologia" -> PlaceCategoryStyle(R.drawable.ic_viaje_chullpa, Color(0xFF80601F))
    "iglesias-y-arquitectura" -> PlaceCategoryStyle(R.drawable.ic_viaje_iglesia, Color(0xFF6B4A6E))
    "museos-y-cultura" -> PlaceCategoryStyle(R.drawable.ic_viaje_museo, Color(0xFF4A5F8A))
    "miradores" -> PlaceCategoryStyle(R.drawable.ic_viaje_mirador, Color(0xFF4A6E3E))
    "turismo-vivencial" -> PlaceCategoryStyle(R.drawable.ic_viaje_vivencial, Color(0xFFA23B4A))
    "restaurante" -> PlaceCategoryStyle(R.drawable.ic_viaje_restaurante, Clay)
    "hospedaje" -> PlaceCategoryStyle(R.drawable.ic_viaje_hospedaje, Clay)
    "transporte" -> PlaceCategoryStyle(R.drawable.ic_viaje_transporte, Clay)
    "servicio-turistico" -> PlaceCategoryStyle(R.drawable.ic_viaje_servicio, Clay)
    // Una categoría nueva creada por el administrador también se ve bien.
    else -> PlaceCategoryStyle(R.drawable.ic_viaje_lugar, if (type == PlaceType.NEGOCIO) Clay else Color(0xFF006A67))
}

val CatalogPlace.categoryStyle: PlaceCategoryStyle get() = placeCategoryStyle(category?.slug, type)
