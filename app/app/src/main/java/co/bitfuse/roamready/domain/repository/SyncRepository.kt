package co.bitfuse.roamready.domain.repository

import co.bitfuse.roamready.domain.model.SyncLog
import co.bitfuse.roamready.domain.model.SyncState
import kotlinx.coroutines.flow.Flow

interface SyncRepository {
    fun observeSyncState(): Flow<SyncState>
    fun observeSyncLogs(): Flow<List<SyncLog>>
    suspend fun syncAll(): Result<Unit>
    suspend fun clearCache()
}
