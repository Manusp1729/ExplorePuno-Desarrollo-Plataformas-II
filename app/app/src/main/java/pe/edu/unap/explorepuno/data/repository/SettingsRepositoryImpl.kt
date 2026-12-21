package pe.edu.unap.explorepuno.data.repository

import pe.edu.unap.explorepuno.core.datastore.RoamReadyPreferencesDataSource
import pe.edu.unap.explorepuno.data.sync.DemoDataInitializer
import pe.edu.unap.explorepuno.domain.model.AppSettings
import pe.edu.unap.explorepuno.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class SettingsRepositoryImpl @Inject constructor(
    private val preferences: RoamReadyPreferencesDataSource,
    private val demoDataInitializer: DemoDataInitializer,
) : SettingsRepository {
    override fun observeSettings(): Flow<AppSettings> = preferences.settings
    override suspend fun setDarkMode(enabled: Boolean) = preferences.setDarkMode(enabled)
    override suspend fun setDynamicColor(enabled: Boolean) = preferences.setDynamicColor(enabled)
    override suspend fun setAutoSync(enabled: Boolean) = preferences.setAutoSync(enabled)
    override suspend fun setCacheExpiration(expirationMillis: Long) =
        preferences.setCacheExpiration(expirationMillis)
    override suspend fun setFirstLaunch(isFirstLaunch: Boolean) =
        preferences.setFirstLaunch(isFirstLaunch)
    override suspend fun resetDemoData() = demoDataInitializer.resetDemoData()
}
