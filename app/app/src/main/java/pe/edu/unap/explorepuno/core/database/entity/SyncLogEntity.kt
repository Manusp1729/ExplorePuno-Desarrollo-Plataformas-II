package pe.edu.unap.explorepuno.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_logs")
data class SyncLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val operation: String,
    val isSuccess: Boolean,
    val message: String,
)
