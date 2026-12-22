package pe.edu.unap.explorepuno.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import pe.edu.unap.explorepuno.domain.model.AppSettings

/** Preferencias del tema en DataStore. La sesión se guarda aparte, cifrada (`core/session`). */
@Singleton
class PreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val settings: Flow<AppSettings> = dataStore.data
        .catch { throwable -> if (throwable is IOException) emit(emptyPreferences()) else throw throwable }
        .map { preferences ->
            AppSettings(
                darkModeEnabled = preferences[Keys.DARK_MODE] ?: false,
                dynamicColorEnabled = preferences[Keys.DYNAMIC_COLOR] ?: false,
            )
        }

    suspend fun setDarkMode(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.DARK_MODE] = enabled }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.DYNAMIC_COLOR] = enabled }
    }

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
    }
}
