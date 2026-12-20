package pe.edu.unap.explorepuno.domain.usecase.settings

import pe.edu.unap.explorepuno.domain.repository.SettingsRepository
import javax.inject.Inject

class UpdateDynamicColorUseCase @Inject constructor(
    private val repository: SettingsRepository,
) {
    suspend operator fun invoke(enabled: Boolean) = repository.setDynamicColor(enabled)
}
