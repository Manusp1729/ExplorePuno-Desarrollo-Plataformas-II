package pe.edu.unap.explorepuno.domain.usecase.saved

import app.cash.turbine.test
import pe.edu.unap.explorepuno.core.testing.FakeSavedPlaceRepository
import pe.edu.unap.explorepuno.core.testing.cachedPlace
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveSavedPlacesUseCaseTest {
    @Test
    fun `saved snapshots flow while offline`() = runTest {
        val repository = FakeSavedPlaceRepository()
        val useCase = ObserveSavedPlacesUseCase(repository)

        useCase().test {
            assertEquals(0, awaitItem().size)
            repository.places.value = listOf(cachedPlace(isSaved = true))
            assertEquals("Belém Tower", awaitItem().single().name)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
