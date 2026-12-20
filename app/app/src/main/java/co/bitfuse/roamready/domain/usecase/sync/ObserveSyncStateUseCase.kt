package co.bitfuse.roamready.domain.usecase.sync

import co.bitfuse.roamready.domain.model.SyncState
import co.bitfuse.roamready.domain.repository.SyncRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveSyncStateUseCase @Inject constructor(
    private val repository: SyncRepository,
) {
    operator fun invoke(): Flow<SyncState> = repository.observeSyncState()
}
