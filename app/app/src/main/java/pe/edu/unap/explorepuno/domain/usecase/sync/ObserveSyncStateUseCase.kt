package pe.edu.unap.explorepuno.domain.usecase.sync

import pe.edu.unap.explorepuno.domain.model.SyncState
import pe.edu.unap.explorepuno.domain.repository.SyncRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveSyncStateUseCase @Inject constructor(
    private val repository: SyncRepository,
) {
    operator fun invoke(): Flow<SyncState> = repository.observeSyncState()
}
