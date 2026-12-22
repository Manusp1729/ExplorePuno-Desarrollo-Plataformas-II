package pe.edu.unap.explorepuno.data.repository

import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import pe.edu.unap.explorepuno.data.local.PreferencesDataSource
import pe.edu.unap.explorepuno.domain.model.AppSettings
import pe.edu.unap.explorepuno.domain.repository.SettingsRepository

class SettingsRepositoryImpl @Inject constructor(
    private val preferences: PreferencesDataSource,
) : SettingsRepository {
    override fun observeSettings(): Flow<AppSettings> = preferences.settings
    override suspend fun setDarkMode(enabled: Boolean) = preferences.setDarkMode(enabled)
    override suspend fun setDynamicColor(enabled: Boolean) = preferences.setDynamicColor(enabled)
}
