package co.bitfuse.roamready.core.network

import co.bitfuse.roamready.data.city.remote.CityDto
import co.bitfuse.roamready.data.place.remote.PlaceDto

interface TravelApiService {
    suspend fun getCities(): List<CityDto>
    suspend fun getCityDetails(cityId: String): CityDto
    suspend fun getPlaces(cityId: String): List<PlaceDto>
}
