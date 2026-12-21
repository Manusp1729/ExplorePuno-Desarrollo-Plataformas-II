package pe.edu.unap.explorepuno.core.network

import pe.edu.unap.explorepuno.data.city.remote.CityDto
import pe.edu.unap.explorepuno.data.place.remote.PlaceDto

interface TravelApiService {
    suspend fun getCities(): List<CityDto>
    suspend fun getCityDetails(cityId: String): CityDto
    suspend fun getPlaces(cityId: String): List<PlaceDto>
}
