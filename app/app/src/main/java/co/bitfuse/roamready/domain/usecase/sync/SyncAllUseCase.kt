package co.bitfuse.roamready.domain.usecase.sync

import co.bitfuse.roamready.domain.repository.SyncRepository
import javax.inject.Inject

class SyncAllUseCase @Inject constructor(
    private val repository: SyncRepository,
) {
    suspend operator fun invoke(): Result<Unit> = repository.syncAll()
}
