package pe.edu.unap.explorepuno.feature.itinerary

import pe.edu.unap.explorepuno.core.testing.FakeCityRepository
import pe.edu.unap.explorepuno.core.testing.FakeItineraryRepository
import pe.edu.unap.explorepuno.core.testing.FakeSavedPlaceRepository
import pe.edu.unap.explorepuno.core.testing.FakeSyncRepository
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.core.testing.cachedCity
import pe.edu.unap.explorepuno.core.testing.cachedPlace
import pe.edu.unap.explorepuno.domain.usecase.city.ObserveCitiesUseCase
import pe.edu.unap.explorepuno.domain.usecase.itinerary.AddPlaceToItineraryUseCase
import pe.edu.unap.explorepuno.domain.usecase.itinerary.CreateItineraryUseCase
import pe.edu.unap.explorepuno.domain.usecase.itinerary.MarkPlaceVisitedUseCase
import pe.edu.unap.explorepuno.domain.usecase.itinerary.ObserveItineraryUseCase
import pe.edu.unap.explorepuno.domain.usecase.itinerary.RemovePlaceFromItineraryUseCase
import pe.edu.unap.explorepuno.domain.usecase.saved.ObserveSavedPlacesUseCase
import pe.edu.unap.explorepuno.domain.usecase.sync.ObserveSyncStateUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ItineraryViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `create add visit and remove flow through state`() = runTest {
        val itineraryRepository = FakeItineraryRepository()
        val place = cachedPlace(isSaved = true)
        itineraryRepository.placeCatalog[place.id] = place
        val savedRepository = FakeSavedPlaceRepository().apply { places.value = listOf(place) }
        val cityRepository = FakeCityRepository().apply { cities.value = listOf(cachedCity()) }
        val viewModel = ItineraryViewModel(
            observeItineraries = ObserveItineraryUseCase(itineraryRepository),
            observeSavedPlaces = ObserveSavedPlacesUseCase(savedRepository),
            observeCities = ObserveCitiesUseCase(cityRepository),
            observeSyncState = ObserveSyncStateUseCase(FakeSyncRepository()),
            createItinerary = CreateItineraryUseCase(itineraryRepository),
            addPlace = AddPlaceToItineraryUseCase(itineraryRepository),
            removePlace = RemovePlaceFromItineraryUseCase(itineraryRepository),
            markVisited = MarkPlaceVisitedUseCase(itineraryRepository),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        advanceUntilIdle()

        viewModel.onTitleChanged("Lisbon weekend")
        viewModel.onCitySelected("lisbon")
        viewModel.create()
        advanceUntilIdle()
        val itineraryId = viewModel.uiState.value.itineraries.single().id
        assertEquals("Lisbon weekend", viewModel.uiState.value.itineraries.single().title)

        viewModel.addPlace(itineraryId, place.id)
        advanceUntilIdle()
        assertEquals("Belém Tower", viewModel.uiState.value.itineraries.single().places.single().name)

        viewModel.markVisited(itineraryId, place.id, true)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.itineraries.single().places.single().isVisited)

        viewModel.removePlace(itineraryId, place.id)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.itineraries.single().places.isEmpty())
    }
}
