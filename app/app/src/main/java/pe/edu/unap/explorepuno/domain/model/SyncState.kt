package pe.edu.unap.explorepuno.domain.model

data class SyncState(
    val isOnline: Boolean,
    val isSyncing: Boolean,
    val lastSuccessfulSync: Long?,
    val lastFailedSync: Long?,
    val cacheStatus: CacheStatus,
    val cachedCitiesCount: Int,
    val cachedPlacesCount: Int,
    val savedPlacesCount: Int,
    val pendingLocalChangesCount: Int = 0,
)

data class SyncLog(
    val id: Long,
    val timestamp: Long,
    val operation: String,
    val isSuccess: Boolean,
    val message: String,
)
