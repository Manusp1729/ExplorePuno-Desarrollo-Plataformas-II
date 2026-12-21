package pe.edu.unap.explorepuno.data.sync

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import pe.edu.unap.explorepuno.core.common.time.Clock
import pe.edu.unap.explorepuno.core.database.RoamReadyDatabase
import pe.edu.unap.explorepuno.core.database.entity.ItineraryEntity
import pe.edu.unap.explorepuno.core.database.entity.SavedPlaceEntity
import pe.edu.unap.explorepuno.core.database.entity.SyncLogEntity
import pe.edu.unap.explorepuno.core.datastore.RoamReadyPreferencesDataSource
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DemoDataInitializerTest {
    private lateinit var database: RoamReadyDatabase
    private lateinit var preferences: RoamReadyPreferencesDataSource
    private lateinit var dataStoreScope: CoroutineScope
    private lateinit var preferencesFile: File

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, RoamReadyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dataStoreScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        preferencesFile = File(context.cacheDir, "reset-${UUID.randomUUID()}.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(scope = dataStoreScope) { preferencesFile }
        preferences = RoamReadyPreferencesDataSource(dataStore)
    }

    @After
    fun tearDown() {
        database.close()
        dataStoreScope.cancel()
        preferencesFile.delete()
    }

    @Test
    fun resetRestoresDemoCacheAndClearsUserDataButKeepsSettings() = runTest {
        preferences.setDarkMode(true)
        preferences.recordSuccessfulSync(1_000L)
        database.savedPlaceDao().upsert(savedPlace())
        database.itineraryDao().upsertItinerary(
            ItineraryEntity("trip-1", "Weekend", "kyoto", 1_000L),
        )
        database.syncDao().insertLog(SyncLogEntity(timestamp = 1_000L, operation = "TEST", isSuccess = true, message = "Before reset"))

        DemoDataInitializer(
            database = database,
            preferences = preferences,
            clock = object : Clock {
                override fun currentTimeMillis(): Long = 2_000L
            },
            ioDispatcher = Dispatchers.IO,
        ).resetDemoData()

        assertEquals(3, database.cityDao().observeCities().first().size)
        assertEquals(9, database.placeDao().observeAllPlaces().first().size)
        assertTrue(database.savedPlaceDao().observeSavedPlaces().first().isEmpty())
        assertTrue(database.itineraryDao().observeItineraries().first().isEmpty())
        assertTrue(database.syncDao().observeLogs().first().isEmpty())
        assertTrue(preferences.settings.first().darkModeEnabled)
        assertFalse(preferences.settings.first().isFirstLaunch)
        assertNull(preferences.syncPreferences.first().lastSuccessfulSync)
    }

    private fun savedPlace() = SavedPlaceEntity(
        placeId = "fushimi-inari",
        cityId = "kyoto",
        name = "Fushimi Inari",
        description = "Shrine gates",
        category = "LANDMARK",
        imageUrl = "image",
        rating = 4.8,
        savedAt = 1_000L,
    )
}
