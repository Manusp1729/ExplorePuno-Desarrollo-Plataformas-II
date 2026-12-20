package pe.edu.unap.explorepuno.domain.usecase.sync

import pe.edu.unap.explorepuno.domain.model.SyncLog
import pe.edu.unap.explorepuno.domain.repository.SyncRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveSyncLogsUseCase @Inject constructor(
    private val repository: SyncRepository,
) {
    operator fun invoke(): Flow<List<SyncLog>> = repository.observeSyncLogs()
}
