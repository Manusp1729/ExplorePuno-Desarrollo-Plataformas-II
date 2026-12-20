package co.bitfuse.roamready.domain.usecase.settings

import co.bitfuse.roamready.domain.repository.SettingsRepository
import javax.inject.Inject

class UpdateThemeUseCase @Inject constructor(
    private val repository: SettingsRepository,
) {
    suspend operator fun invoke(darkModeEnabled: Boolean) =
        repository.setDarkMode(darkModeEnabled)
}
