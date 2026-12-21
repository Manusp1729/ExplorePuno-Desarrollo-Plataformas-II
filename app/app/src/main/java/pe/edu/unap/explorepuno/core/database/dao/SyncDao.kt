package pe.edu.unap.explorepuno.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import pe.edu.unap.explorepuno.core.database.entity.SyncLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncDao {
    @Query("SELECT * FROM sync_logs ORDER BY timestamp DESC LIMIT :limit")
    fun observeLogs(limit: Int = 50): Flow<List<SyncLogEntity>>

    @Insert
    suspend fun insertLog(log: SyncLogEntity)

    @Query("DELETE FROM sync_logs")
    suspend fun deleteLogs()
}
