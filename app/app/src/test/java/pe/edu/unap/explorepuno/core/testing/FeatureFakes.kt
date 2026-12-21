package pe.edu.unap.explorepuno.core.testing

import pe.edu.unap.explorepuno.core.common.time.Clock
import pe.edu.unap.explorepuno.domain.model.CacheStatus
import pe.edu.unap.explorepuno.domain.model.AppSettings
import pe.edu.unap.explorepuno.domain.model.City
import pe.edu.unap.explorepuno.domain.model.Itinerary
import pe.edu.unap.explorepuno.domain.model.ItineraryPlace
import pe.edu.unap.explorepuno.domain.model.Place
import pe.edu.unap.explorepuno.domain.model.PlaceCategory
import pe.edu.unap.explorepuno.domain.model.SyncLog
import pe.edu.unap.explorepuno.domain.model.SyncState
import pe.edu.unap.explorepuno.domain.repository.CityRepository
import pe.edu.unap.explorepuno.domain.repository.ItineraryRepository
import pe.edu.unap.explorepuno.domain.repository.PlaceRepository
import pe.edu.unap.explorepuno.domain.repository.SavedPlaceRepository
import pe.edu.unap.explorepuno.domain.repository.SettingsRepository
import pe.edu.unap.explorepuno.domain.repository.SyncRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeClock(var now: Long = 10_000L) : Clock {
    override fun currentTimeMillis(): Long = now
}

class FakeCityRepository : CityRepository {
    val cities = MutableStateFlow<List<City>>(emptyList())
    var refreshResult: Result<Unit> = Result.success(Unit)
    var refreshGate: CompletableDeferred<Unit>? = null
    var refreshCalls = 0

    override fun observeCities(): Flow<List<City>> = cities
    override fun observeCity(cityId: String): Flow<City?> =
        cities.map { values -> values.firstOrNull { it.id == cityId } }

    override suspend fun refreshCities(): Result<Unit> {
        refreshCalls++
        refreshGate?.await()
        return refreshResult
    }

    override suspend fun refreshCity(cityId: String): Result<Unit> = refreshCities()
}

class FakePlaceRepository : PlaceRepository {
    val places = MutableStateFlow<List<Place>>(emptyList())

    override fun observePlaces(cityId: String): Flow<List<Place>> =
        places.map { values -> values.filter { it.cityId == cityId } }

    override fun observePlace(placeId: String): Flow<Place?> =
        places.map { values -> values.firstOrNull { it.id == placeId } }

    override suspend fun refreshPlaces(cityId: String): Result<Unit> = Result.success(Unit)
}

class FakeSavedPlaceRepository : SavedPlaceRepository {
    val places = MutableStateFlow<List<Place>>(emptyList())
    val savedIds = mutableListOf<String>()
    val unsavedIds = mutableListOf<String>()

    override fun observeSavedPlaces(): Flow<List<Place>> = places

    override suspend fun savePlace(placeId: String) {
        savedIds += placeId
    }

    override suspend fun unsavePlace(placeId: String) {
        unsavedIds += placeId
        places.value = places.value.filterNot { it.id == placeId }
    }
}

class FakeSyncRepository : SyncRepository {
    val state = MutableStateFlow(syncState())
    val logs = MutableStateFlow<List<SyncLog>>(emptyList())
    var syncResult: Result<Unit> = Result.success(Unit)
    var syncCalls = 0
    var clearCalls = 0
    var clearFailure: Throwable? = null

    override fun observeSyncState(): Flow<SyncState> = state
    override fun observeSyncLogs(): Flow<List<SyncLog>> = logs
    override suspend fun syncAll(): Result<Unit> {
        syncCalls++
        return syncResult
    }

    override suspend fun clearCache() {
        clearCalls++
        clearFailure?.let { throw it }
    }
}

class FakeSettingsRepository : SettingsRepository {
    val settings = MutableStateFlow(AppSettings(isFirstLaunch = false))
    var resetCalls = 0
    var failure: Throwable? = null

    override fun observeSettings(): Flow<AppSettings> = settings

    override suspend fun setDarkMode(enabled: Boolean) = update {
        it.copy(darkModeEnabled = enabled)
    }

    override suspend fun setDynamicColor(enabled: Boolean) = update {
        it.copy(dynamicColorEnabled = enabled)
    }

    override suspend fun setAutoSync(enabled: Boolean) = update {
        it.copy(autoSyncEnabled = enabled)
    }

    override suspend fun setCacheExpiration(expirationMillis: Long) = update {
        it.copy(cacheExpirationMillis = expirationMillis)
    }

    override suspend fun setFirstLaunch(isFirstLaunch: Boolean) = update {
        it.copy(isFirstLaunch = isFirstLaunch)
    }

    override suspend fun resetDemoData() {
        failure?.let { throw it }
        resetCalls++
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        failure?.let { throw it }
        settings.value = transform(settings.value)
    }
}

class FakeItineraryRepository : ItineraryRepository {
    val itineraries = MutableStateFlow<List<Itinerary>>(emptyList())
    val placeCatalog = mutableMapOf<String, Place>()
    val createdIds = mutableListOf<String>()
    val addedPlaces = mutableListOf<Pair<String, String>>()
    val removedPlaces = mutableListOf<Pair<String, String>>()
    val visitedUpdates = mutableListOf<Triple<String, String, Boolean>>()

    override fun observeItineraries(): Flow<List<Itinerary>> = itineraries
    override fun observeItinerary(itineraryId: String): Flow<Itinerary?> =
        itineraries.map { values -> values.firstOrNull { it.id == itineraryId } }

    override suspend fun createItinerary(id: String, title: String, cityId: String) {
        createdIds += id
        itineraries.value = itineraries.value + Itinerary(id, title, cityId, emptyList())
    }

    override suspend fun addPlace(itineraryId: String, placeId: String) {
        addedPlaces += itineraryId to placeId
        val place = requireNotNull(placeCatalog[placeId])
        itineraries.value = itineraries.value.map { itinerary ->
            if (itinerary.id == itineraryId) {
                itinerary.copy(
                    places = itinerary.places + ItineraryPlace(place, itinerary.places.size, false),
                )
            } else itinerary
        }
    }

    override suspend fun removePlace(itineraryId: String, placeId: String) {
        removedPlaces += itineraryId to placeId
        itineraries.value = itineraries.value.map { itinerary ->
            if (itinerary.id == itineraryId) {
                itinerary.copy(places = itinerary.places.filterNot { it.place.id == placeId })
            } else itinerary
        }
    }

    override suspend fun markVisited(itineraryId: String, placeId: String, isVisited: Boolean) {
        visitedUpdates += Triple(itineraryId, placeId, isVisited)
        itineraries.value = itineraries.value.map { itinerary ->
            if (itinerary.id == itineraryId) {
                itinerary.copy(
                    places = itinerary.places.map { item ->
                        if (item.place.id == placeId) item.copy(isVisited = isVisited) else item
                    },
                )
            } else itinerary
        }
    }
}

fun cachedCity(
    id: String = "lisbon",
    name: String = "Lisbon",
    country: String = "Portugal",
) = City(
    id = id,
    name = name,
    country = country,
    description = "A cached city guide",
    imageUrl = "",
    travelTips = listOf("Start early"),
    lastUpdated = 9_000L,
    cacheStatus = CacheStatus.FRESH,
)

fun cachedPlace(
    id: String = "belem-tower",
    cityId: String = "lisbon",
    name: String = "Belém Tower",
    category: PlaceCategory = PlaceCategory.LANDMARK,
    isSaved: Boolean = false,
) = Place(
    id = id,
    cityId = cityId,
    name = name,
    description = "Riverside landmark",
    category = category,
    imageUrl = "",
    rating = 4.6,
    isSaved = isSaved,
)

fun syncState(
    isOnline: Boolean = true,
    cacheStatus: CacheStatus = CacheStatus.FRESH,
) = SyncState(
    isOnline = isOnline,
    isSyncing = false,
    lastSuccessfulSync = 9_000L,
    lastFailedSync = null,
    cacheStatus = cacheStatus,
    cachedCitiesCount = 1,
    cachedPlacesCount = 1,
    savedPlacesCount = 0,
)
