package pe.edu.unap.explorepuno.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.cash.turbine.test
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class RoamReadyPreferencesDataSourceTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test
    fun `settings and sync metadata persist and emit`() = runTest {
        val dataStoreScope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler))
        val file = File(temporaryFolder.newFolder(), "settings.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(scope = dataStoreScope) { file }
        val source = RoamReadyPreferencesDataSource(dataStore)

        source.settings.test {
            val defaults = awaitItem()
            assertFalse(defaults.darkModeEnabled)
            assertTrue(defaults.autoSyncEnabled)

            source.setDarkMode(true)
            assertTrue(awaitItem().darkModeEnabled)
            source.setAutoSync(false)
            assertFalse(awaitItem().autoSyncEnabled)
            source.setCacheExpiration(123_000L)
            assertEquals(123_000L, awaitItem().cacheExpirationMillis)
            cancelAndIgnoreRemainingEvents()
        }

        source.recordSuccessfulSync(42L)
        assertEquals(42L, source.syncPreferences.first().lastSuccessfulSync)
        source.clearSyncMetadata()
        assertNull(source.syncPreferences.first().lastSuccessfulSync)
        dataStoreScope.cancel()
    }
}
