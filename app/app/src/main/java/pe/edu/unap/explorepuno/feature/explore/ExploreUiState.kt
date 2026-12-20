package pe.edu.unap.explorepuno.feature.explore

import pe.edu.unap.explorepuno.domain.model.CacheStatus
import pe.edu.unap.explorepuno.domain.model.City

data class ExploreUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val query: String = "",
    val cities: List<CityUiModel> = emptyList(),
    val isOnline: Boolean = true,
    val cacheStatus: CacheStatus = CacheStatus.EMPTY,
    val lastSyncText: String? = null,
    val errorMessage: String? = null,
)

data class CityUiModel(
    val id: String,
    val name: String,
    val country: String,
    val description: String,
    val imageUrl: String,
    val lastUpdatedText: String,
    val cacheStatus: CacheStatus,
)

fun City.toUiModel(lastUpdatedText: String) = CityUiModel(
    id = id,
    name = name,
    country = country,
    description = description,
    imageUrl = imageUrl,
    lastUpdatedText = lastUpdatedText,
    cacheStatus = cacheStatus,
)
