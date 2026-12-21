package pe.edu.unap.explorepuno.core.network

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoCatalogDataSourceTest {
    private val api = DemoCatalogDataSource()

    @Test
    fun `demo catalog exposes deterministic city and place data`() = runTest {
        val cities = api.getCities()
        val kyoto = api.getCityDetails("kyoto")
        val places = api.getPlaces("kyoto")

        assertEquals(3, cities.size)
        assertEquals("Kyoto", kyoto.name)
        assertTrue(places.isNotEmpty())
        assertTrue(places.all { it.cityId == "kyoto" })
    }
}
