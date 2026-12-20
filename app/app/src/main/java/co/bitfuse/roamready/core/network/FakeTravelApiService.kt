package co.bitfuse.roamready.core.network

import co.bitfuse.roamready.data.city.remote.CityDto
import co.bitfuse.roamready.data.place.remote.PlaceDto
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

private const val SHOULD_THROW_ERROR = false
private const val ARTIFICIAL_DELAY_MILLIS = 450L

@Singleton
class FakeTravelApiService @Inject constructor() : TravelApiService {
    override suspend fun getCities(): List<CityDto> {
        simulateRequest()
        return DemoTravelData.cities
    }

    override suspend fun getCityDetails(cityId: String): CityDto {
        simulateRequest()
        return DemoTravelData.cities.firstOrNull { it.id == cityId }
            ?: throw NoSuchElementException("Unknown city: $cityId")
    }

    override suspend fun getPlaces(cityId: String): List<PlaceDto> {
        simulateRequest()
        return DemoTravelData.places.filter { it.cityId == cityId }
    }

    private suspend fun simulateRequest() {
        delay(ARTIFICIAL_DELAY_MILLIS)
        if (SHOULD_THROW_ERROR) error("Simulated travel API failure")
    }
}
