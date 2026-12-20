package pe.edu.unap.explorepuno.domain.repository

import pe.edu.unap.explorepuno.domain.model.SyncLog
import pe.edu.unap.explorepuno.domain.model.SyncState
import kotlinx.coroutines.flow.Flow

interface SyncRepository {
    fun observeSyncState(): Flow<SyncState>
    fun observeSyncLogs(): Flow<List<SyncLog>>
    suspend fun syncAll(): Result<Unit>
    suspend fun clearCache()
}
