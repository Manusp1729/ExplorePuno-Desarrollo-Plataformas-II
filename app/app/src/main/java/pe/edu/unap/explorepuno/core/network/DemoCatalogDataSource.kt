package pe.edu.unap.explorepuno.core.network

import pe.edu.unap.explorepuno.data.city.remote.CityDto
import pe.edu.unap.explorepuno.data.place.remote.PlaceDto
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Catálogo de muestra heredado de RoamReady, sin la demora ni los errores simulados de su API falsa.
 *
 * Es temporal: mantiene Explorar funcionando mientras I2 publica `GET /lugares` y `GET /lugares/{id}`
 * (pasos 2.5 a 2.7 del esqueleto). Entonces I2 crea su interfaz Retrofit (como [ExplorePunoApi]),
 * conecta su repositorio y borra esta clase y [DemoTravelData]. La sesión, el perfil y las
 * categorías ya van al backend real por Retrofit.
 */
@Singleton
class DemoCatalogDataSource @Inject constructor() : TravelApiService {
    override suspend fun getCities(): List<CityDto> = DemoTravelData.cities

    override suspend fun getCityDetails(cityId: String): CityDto =
        DemoTravelData.cities.firstOrNull { it.id == cityId }
            ?: throw NoSuchElementException("Ciudad desconocida: $cityId")

    override suspend fun getPlaces(cityId: String): List<PlaceDto> =
        DemoTravelData.places.filter { it.cityId == cityId }
}
