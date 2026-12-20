package pe.edu.unap.explorepuno.domain.usecase.settings

import pe.edu.unap.explorepuno.domain.model.AppSettings
import pe.edu.unap.explorepuno.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveSettingsUseCase @Inject constructor(
    private val repository: SettingsRepository,
) {
    operator fun invoke(): Flow<AppSettings> = repository.observeSettings()
}
