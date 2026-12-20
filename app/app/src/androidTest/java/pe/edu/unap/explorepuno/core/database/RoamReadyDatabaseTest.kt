package pe.edu.unap.explorepuno.core.database

import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import pe.edu.unap.explorepuno.core.database.entity.CityEntity
import pe.edu.unap.explorepuno.core.database.entity.ItineraryEntity
import pe.edu.unap.explorepuno.core.database.entity.ItineraryPlaceEntity
import pe.edu.unap.explorepuno.core.database.entity.PlaceEntity
import pe.edu.unap.explorepuno.core.database.entity.SavedPlaceEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoamReadyDatabaseTest {
    private lateinit var database: RoamReadyDatabase

    @Before
    fun createDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, RoamReadyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun cityDao_insertsAndObservesCities() = runTest {
        val city = city()
        database.cityDao().upsertCities(listOf(city))

        assertEquals(listOf(city), database.cityDao().observeCities().first())
        assertEquals(city, database.cityDao().observeCity(city.id).first())
    }

    @Test
    fun placeDao_insertsAndObservesPlacesByCity() = runTest {
        val place = place()
        database.placeDao().upsertPlaces(listOf(place))

        assertEquals(listOf(place), database.placeDao().observePlaces(place.cityId).first())
        assertEquals(place, database.placeDao().observePlace(place.id).first())
    }

    @Test
    fun savedPlaceDao_savesAndUnsavesSnapshot() = runTest {
        val saved = savedPlace()
        database.savedPlaceDao().upsert(saved)
        assertEquals(listOf(saved), database.savedPlaceDao().observeSavedPlaces().first())

        database.savedPlaceDao().delete(saved.placeId)
        assertTrue(database.savedPlaceDao().observeSavedPlaces().first().isEmpty())
    }

    @Test
    fun clearingCache_preservesSavedOfflineData() = runTest {
        database.cityDao().upsertCities(listOf(city()))
        database.placeDao().upsertPlaces(listOf(place()))
        database.savedPlaceDao().upsert(savedPlace())

        database.withTransaction {
            database.placeDao().deleteAll()
            database.cityDao().deleteAll()
        }

        assertTrue(database.cityDao().observeCities().first().isEmpty())
        assertTrue(database.placeDao().observeAllPlaces().first().isEmpty())
        assertEquals(1, database.savedPlaceDao().observeSavedPlaces().first().size)
    }

    @Test
    fun itineraryDao_supportsOfflineCrud() = runTest {
        val itinerary = ItineraryEntity("trip-1", "Kyoto weekend", "kyoto", 1_000L)
        val itineraryPlace = itineraryPlace()
        database.itineraryDao().upsertItinerary(itinerary)
        database.itineraryDao().upsertItineraryPlace(itineraryPlace)

        assertEquals(itinerary, database.itineraryDao().observeItinerary(itinerary.id).first())
        assertEquals(listOf(itineraryPlace), database.itineraryDao().observeItineraryPlaces(itinerary.id).first())

        database.itineraryDao().setVisited(itinerary.id, itineraryPlace.placeId, true)
        assertTrue(database.itineraryDao().observeItineraryPlaces(itinerary.id).first().single().isVisited)

        database.itineraryDao().removePlace(itinerary.id, itineraryPlace.placeId)
        assertTrue(database.itineraryDao().observeItineraryPlaces(itinerary.id).first().isEmpty())
        database.itineraryDao().deleteItinerary(itinerary.id)
        assertNull(database.itineraryDao().observeItinerary(itinerary.id).first())
    }

    private fun city() = CityEntity(
        id = "kyoto",
        name = "Kyoto",
        country = "Japan",
        description = "Historic city",
        imageUrl = "image",
        travelTips = listOf("Start early", "Carry cash"),
        lastUpdated = 1_000L,
    )

    private fun place() = PlaceEntity(
        id = "fushimi-inari",
        cityId = "kyoto",
        name = "Fushimi Inari",
        description = "Shrine gates",
        category = "LANDMARK",
        imageUrl = "image",
        rating = 4.8,
        lastUpdated = 1_000L,
    )

    private fun savedPlace() = SavedPlaceEntity(
        placeId = "fushimi-inari",
        cityId = "kyoto",
        name = "Fushimi Inari",
        description = "Shrine gates",
        category = "LANDMARK",
        imageUrl = "image",
        rating = 4.8,
        savedAt = 2_000L,
    )

    private fun itineraryPlace() = ItineraryPlaceEntity(
        itineraryId = "trip-1",
        placeId = "fushimi-inari",
        cityId = "kyoto",
        name = "Fushimi Inari",
        description = "Shrine gates",
        category = "LANDMARK",
        imageUrl = "image",
        rating = 4.8,
        position = 0,
        isVisited = false,
        addedAt = 2_000L,
    )
}
