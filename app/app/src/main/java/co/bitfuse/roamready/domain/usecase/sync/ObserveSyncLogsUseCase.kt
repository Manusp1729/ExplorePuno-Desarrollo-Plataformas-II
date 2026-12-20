package co.bitfuse.roamready.domain.usecase.sync

import co.bitfuse.roamready.domain.model.SyncLog
import co.bitfuse.roamready.domain.repository.SyncRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveSyncLogsUseCase @Inject constructor(
    private val repository: SyncRepository,
) {
    operator fun invoke(): Flow<List<SyncLog>> = repository.observeSyncLogs()
}
