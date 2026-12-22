package pe.edu.unap.explorepuno.domain.repository

import kotlinx.coroutines.flow.Flow
import pe.edu.unap.explorepuno.domain.model.AppSettings

/** Preferencias locales de la app (tema). */
interface SettingsRepository {
    fun observeSettings(): Flow<AppSettings>
    suspend fun setDarkMode(enabled: Boolean)
}
