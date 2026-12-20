package co.bitfuse.roamready.core.network

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeTravelApiServiceTest {
    private val api = FakeTravelApiService()

    @Test
    fun `fake API exposes deterministic city and place data`() = runTest {
        val cities = api.getCities()
        val kyoto = api.getCityDetails("kyoto")
        val places = api.getPlaces("kyoto")

        assertEquals(3, cities.size)
        assertEquals("Kyoto", kyoto.name)
        assertTrue(places.isNotEmpty())
        assertTrue(places.all { it.cityId == "kyoto" })
    }
}
