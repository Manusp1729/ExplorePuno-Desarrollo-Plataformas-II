package pe.edu.unap.explorepuno.domain.usecase.city

import pe.edu.unap.explorepuno.core.testing.cachedCity
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchCitiesUseCaseTest {
    private val search = SearchCitiesUseCase()
    private val cities = listOf(
        cachedCity(),
        cachedCity(id = "kyoto", name = "Kyoto", country = "Japan"),
    )

    @Test
    fun `search matches name and country ignoring case`() {
        assertEquals(listOf("kyoto"), search(cities, "KYO").map { it.id })
        assertEquals(listOf("lisbon"), search(cities, "portugal").map { it.id })
    }

    @Test
    fun `blank search preserves all cities`() {
        assertEquals(cities, search(cities, "  "))
    }
}
