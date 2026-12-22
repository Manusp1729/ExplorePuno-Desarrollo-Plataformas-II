package pe.edu.unap.explorepuno.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * El modo oscuro se guarda y se vuelve a leer. Se usa un DataStore en memoria: el de archivo fallaba
 * en Windows al renombrar el archivo temporal, aunque el código de la app estaba bien.
 */
class PreferencesDataSourceTest {
    private class InMemoryDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            transform(state.value).also { state.value = it }
    }

    @Test
    fun `el modo oscuro empieza apagado y queda guardado al activarlo`() = runTest {
        val source = PreferencesDataSource(InMemoryDataStore())

        assertFalse(source.settings.first().darkModeEnabled)
        assertFalse("color dinámico apagado por defecto: se ven los colores de Puno", source.settings.first().dynamicColorEnabled)

        source.setDarkMode(true)
        assertTrue(source.settings.first().darkModeEnabled)

        source.setDarkMode(false)
        assertFalse(source.settings.first().darkModeEnabled)
    }

    @Test
    fun `los colores del telefono se activan y desactivan sin tocar el modo oscuro`() = runTest {
        val source = PreferencesDataSource(InMemoryDataStore())

        source.setDynamicColor(true)
        assertTrue(source.settings.first().dynamicColorEnabled)
        assertFalse(source.settings.first().darkModeEnabled)

        source.setDynamicColor(false)
        assertFalse(source.settings.first().dynamicColorEnabled)
    }
}
