package pe.edu.unap.explorepuno.feature.citydetail

import pe.edu.unap.explorepuno.domain.model.CacheStatus
import pe.edu.unap.explorepuno.domain.model.City
import pe.edu.unap.explorepuno.domain.model.Place
import java.util.Locale

data class CityDetailUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val city: CityDetailUiModel? = null,
    val popularPlaces: List<PlacePreviewUiModel> = emptyList(),
    val isOnline: Boolean = true,
    val lastSyncText: String? = null,
    val errorMessage: String? = null,
)

data class CityDetailUiModel(
    val id: String,
    val name: String,
    val country: String,
    val description: String,
    val imageUrl: String,
    val travelTips: List<String>,
    val lastUpdatedText: String,
    val cacheStatus: CacheStatus,
)

data class PlacePreviewUiModel(
    val id: String,
    val name: String,
    val category: String,
    val rating: String,
)

fun City.toDetailUiModel(lastUpdatedText: String) = CityDetailUiModel(
    id = id,
    name = name,
    country = country,
    description = description,
    imageUrl = imageUrl,
    travelTips = travelTips,
    lastUpdatedText = lastUpdatedText,
    cacheStatus = cacheStatus,
)

fun Place.toPreviewUiModel() = PlacePreviewUiModel(
    id = id,
    name = name,
    category = category.name.lowercase().replaceFirstChar(Char::uppercase),
    rating = String.format(Locale.US, "%.1f", rating),
)
