package pe.edu.unap.explorepuno.feature.synccenter

import pe.edu.unap.explorepuno.domain.model.CacheStatus

data class SyncCenterUiState(
    val isOnline: Boolean = true,
    val isSyncing: Boolean = false,
    val lastSuccessfulSyncText: String = "Never",
    val lastFailedSyncText: String? = null,
    val cacheStatus: CacheStatus = CacheStatus.EMPTY,
    val cachedCitiesCount: Int = 0,
    val cachedPlacesCount: Int = 0,
    val savedPlacesCount: Int = 0,
    val pendingLocalChangesCount: Int = 0,
    val logs: List<SyncLogUiModel> = emptyList(),
    val showClearCacheDialog: Boolean = false,
    val errorMessage: String? = null,
)

data class SyncLogUiModel(
    val id: Long,
    val operation: String,
    val statusText: String,
    val message: String,
    val timeText: String,
)

sealed interface SyncCenterEffect {
    data class ShowSnackbar(val message: String) : SyncCenterEffect
}
