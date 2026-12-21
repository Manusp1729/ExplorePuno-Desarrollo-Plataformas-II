package pe.edu.unap.explorepuno.domain.usecase.city

import pe.edu.unap.explorepuno.core.testing.FakeCityRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RefreshCitiesUseCaseTest {
    @Test
    fun `refresh delegates to repository and returns result`() = runTest {
        val repository = FakeCityRepository()
        val result = RefreshCitiesUseCase(repository)()

        assertTrue(result.isSuccess)
        assertEquals(1, repository.refreshCalls)
    }
}
