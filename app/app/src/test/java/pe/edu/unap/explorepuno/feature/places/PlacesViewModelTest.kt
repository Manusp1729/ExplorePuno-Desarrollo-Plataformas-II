package pe.edu.unap.explorepuno.feature.places

import androidx.lifecycle.SavedStateHandle
import pe.edu.unap.explorepuno.core.common.time.RelativeTimeFormatter
import pe.edu.unap.explorepuno.core.testing.FakeCityRepository
import pe.edu.unap.explorepuno.core.testing.FakeClock
import pe.edu.unap.explorepuno.core.testing.FakePlaceRepository
import pe.edu.unap.explorepuno.core.testing.FakeSavedPlaceRepository
import pe.edu.unap.explorepuno.core.testing.FakeSyncRepository
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.core.testing.cachedCity
import pe.edu.unap.explorepuno.core.testing.cachedPlace
import pe.edu.unap.explorepuno.domain.model.PlaceCategory
import pe.edu.unap.explorepuno.domain.usecase.city.ObserveCityDetailUseCase
import pe.edu.unap.explorepuno.domain.usecase.place.FilterPlacesUseCase
import pe.edu.unap.explorepuno.domain.usecase.place.ObservePlacesUseCase
import pe.edu.unap.explorepuno.domain.usecase.place.RefreshPlacesUseCase
import pe.edu.unap.explorepuno.domain.usecase.place.SavePlaceUseCase
import pe.edu.unap.explorepuno.domain.usecase.place.SearchPlacesUseCase
import pe.edu.unap.explorepuno.domain.usecase.place.UnsavePlaceUseCase
import pe.edu.unap.explorepuno.domain.usecase.sync.ObserveSyncStateUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlacesViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `search filter and save events operate on cached places`() = runTest {
        val cityRepository = FakeCityRepository().apply { cities.value = listOf(cachedCity()) }
        val placeRepository = FakePlaceRepository().apply {
            places.value = listOf(
                cachedPlace(),
                cachedPlace(id = "market", name = "Food Market", category = PlaceCategory.FOOD),
            )
        }
        val savedRepository = FakeSavedPlaceRepository()
        val viewModel = PlacesViewModel(
            savedStateHandle = SavedStateHandle(mapOf("cityId" to "lisbon")),
            observePlaces = ObservePlacesUseCase(placeRepository),
            observeCity = ObserveCityDetailUseCase(cityRepository),
            observeSyncState = ObserveSyncStateUseCase(FakeSyncRepository()),
            refreshPlaces = RefreshPlacesUseCase(placeRepository),
            savePlace = SavePlaceUseCase(savedRepository),
            unsavePlace = UnsavePlaceUseCase(savedRepository),
            searchPlaces = SearchPlacesUseCase(),
            filterPlaces = FilterPlacesUseCase(),
            timeFormatter = RelativeTimeFormatter(FakeClock()),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        advanceUntilIdle()

        viewModel.onCategorySelected(PlaceCategory.FOOD)
        advanceUntilIdle()
        assertEquals(listOf("market"), viewModel.uiState.value.places.map { it.id })

        viewModel.onCategorySelected(null)
        viewModel.onSearchQueryChanged("tower")
        advanceUntilIdle()
        assertEquals(listOf("belem-tower"), viewModel.uiState.value.places.map { it.id })

        viewModel.onSaveToggled(viewModel.uiState.value.places.single())
        advanceUntilIdle()
        assertEquals(listOf("belem-tower"), savedRepository.savedIds)
    }
}
