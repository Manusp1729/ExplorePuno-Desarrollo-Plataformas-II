package pe.edu.unap.explorepuno.data.repository

import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import pe.edu.unap.explorepuno.core.datastore.RoamReadyPreferencesDataSource
import pe.edu.unap.explorepuno.domain.model.AppSettings
import pe.edu.unap.explorepuno.domain.repository.SettingsRepository

class SettingsRepositoryImpl @Inject constructor(
    private val preferences: RoamReadyPreferencesDataSource,
) : SettingsRepository {
    override fun observeSettings(): Flow<AppSettings> = preferences.settings
    override suspend fun setDarkMode(enabled: Boolean) = preferences.setDarkMode(enabled)
}
