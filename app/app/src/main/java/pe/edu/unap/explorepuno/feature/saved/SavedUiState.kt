package pe.edu.unap.explorepuno.feature.saved

import pe.edu.unap.explorepuno.domain.model.Place
import java.util.Locale

data class SavedUiState(
    val isLoading: Boolean = true,
    val groups: List<SavedCityGroupUiModel> = emptyList(),
    val isOnline: Boolean = true,
    val errorMessage: String? = null,
)

data class SavedCityGroupUiModel(
    val cityId: String,
    val cityName: String,
    val places: List<SavedPlaceUiModel>,
)

data class SavedPlaceUiModel(
    val id: String,
    val name: String,
    val description: String,
    val categoryText: String,
    val imageUrl: String,
    val ratingText: String,
)

fun Place.toSavedUiModel() = SavedPlaceUiModel(
    id = id,
    name = name,
    description = description,
    categoryText = category.name.lowercase().replaceFirstChar(Char::uppercase),
    imageUrl = imageUrl,
    ratingText = String.format(Locale.US, "%.1f", rating),
)
