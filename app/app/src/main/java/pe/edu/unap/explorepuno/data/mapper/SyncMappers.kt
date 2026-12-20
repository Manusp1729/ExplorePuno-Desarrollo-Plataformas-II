package pe.edu.unap.explorepuno.data.mapper

import pe.edu.unap.explorepuno.core.database.entity.SyncLogEntity
import pe.edu.unap.explorepuno.domain.model.SyncLog

fun SyncLogEntity.toDomain(): SyncLog = SyncLog(
    id = id,
    timestamp = timestamp,
    operation = operation,
    isSuccess = isSuccess,
    message = message,
)
