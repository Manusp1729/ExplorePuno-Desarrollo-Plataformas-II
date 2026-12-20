package co.bitfuse.roamready.domain.usecase.settings

import co.bitfuse.roamready.domain.repository.SettingsRepository
import javax.inject.Inject

class UpdateCacheExpirationUseCase @Inject constructor(
    private val repository: SettingsRepository,
) {
    suspend operator fun invoke(expirationMillis: Long) =
        repository.setCacheExpiration(expirationMillis)
}
