package pe.edu.unap.explorepuno.domain.usecase.itinerary

import app.cash.turbine.test
import pe.edu.unap.explorepuno.core.testing.FakeItineraryRepository
import pe.edu.unap.explorepuno.core.testing.cachedPlace
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ItineraryUseCasesTest {
    @Test
    fun `create add visit and remove update offline repository`() = runTest {
        val repository = FakeItineraryRepository()
        repository.placeCatalog["belem-tower"] = cachedPlace(isSaved = true)
        CreateItineraryUseCase(repository)("Lisbon weekend", "lisbon")
        val itineraryId = repository.createdIds.single()

        AddPlaceToItineraryUseCase(repository)(itineraryId, "belem-tower")
        MarkPlaceVisitedUseCase(repository)(itineraryId, "belem-tower", true)
        assertTrue(repository.itineraries.value.single().places.single().isVisited)

        RemovePlaceFromItineraryUseCase(repository)(itineraryId, "belem-tower")
        assertTrue(repository.itineraries.value.single().places.isEmpty())
    }

    @Test
    fun `observe itinerary emits local mutations`() = runTest {
        val repository = FakeItineraryRepository()
        val observe = ObserveItineraryUseCase(repository)

        observe().test {
            assertTrue(awaitItem().isEmpty())
            CreateItineraryUseCase(repository)("Offline trip", "lisbon")
            assertEquals("Offline trip", awaitItem().single().title)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
