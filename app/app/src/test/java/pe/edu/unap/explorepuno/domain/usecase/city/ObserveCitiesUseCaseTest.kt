package pe.edu.unap.explorepuno.domain.usecase.city

import app.cash.turbine.test
import pe.edu.unap.explorepuno.core.testing.FakeCityRepository
import pe.edu.unap.explorepuno.core.testing.cachedCity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveCitiesUseCaseTest {
    @Test
    fun `cached repository updates flow through use case`() = runTest {
        val repository = FakeCityRepository()
        val useCase = ObserveCitiesUseCase(repository)

        useCase().test {
            assertEquals(emptyList<Any>(), awaitItem())
            repository.cities.value = listOf(cachedCity())
            assertEquals("Lisbon", awaitItem().single().name)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
