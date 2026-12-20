package co.bitfuse.roamready.feature.places

import co.bitfuse.roamready.domain.model.CacheStatus
import co.bitfuse.roamready.domain.model.Place
import co.bitfuse.roamready.domain.model.PlaceCategory
import java.util.Locale

data class PlacesUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val cityName: String = "Places",
    val query: String = "",
    val selectedCategory: PlaceCategory? = null,
    val places: List<PlaceUiModel> = emptyList(),
    val isOnline: Boolean = true,
    val cacheStatus: CacheStatus = CacheStatus.EMPTY,
    val lastSyncText: String? = null,
    val errorMessage: String? = null,
)

data class PlaceUiModel(
    val id: String,
    val cityId: String,
    val name: String,
    val description: String,
    val category: PlaceCategory,
    val categoryText: String,
    val imageUrl: String,
    val ratingText: String,
    val isSaved: Boolean,
)

fun Place.toUiModel() = PlaceUiModel(
    id = id,
    cityId = cityId,
    name = name,
    description = description,
    category = category,
    categoryText = category.name.lowercase().replaceFirstChar(Char::uppercase),
    imageUrl = imageUrl,
    ratingText = String.format(Locale.US, "%.1f", rating),
    isSaved = isSaved,
)
