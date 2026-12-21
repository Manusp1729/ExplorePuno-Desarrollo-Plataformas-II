package pe.edu.unap.explorepuno.domain.usecase.sync

import pe.edu.unap.explorepuno.domain.repository.SyncRepository
import javax.inject.Inject

class ClearCacheUseCase @Inject constructor(
    private val repository: SyncRepository,
) {
    suspend operator fun invoke() = repository.clearCache()
}
