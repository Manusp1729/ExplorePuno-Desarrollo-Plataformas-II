package co.bitfuse.roamready.domain.usecase.settings

import co.bitfuse.roamready.domain.model.AppSettings
import co.bitfuse.roamready.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveSettingsUseCase @Inject constructor(
    private val repository: SettingsRepository,
) {
    operator fun invoke(): Flow<AppSettings> = repository.observeSettings()
}
