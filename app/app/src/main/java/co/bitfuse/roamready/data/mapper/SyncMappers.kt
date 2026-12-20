package co.bitfuse.roamready.data.mapper

import co.bitfuse.roamready.core.database.entity.SyncLogEntity
import co.bitfuse.roamready.domain.model.SyncLog

fun SyncLogEntity.toDomain(): SyncLog = SyncLog(
    id = id,
    timestamp = timestamp,
    operation = operation,
    isSuccess = isSuccess,
    message = message,
)
