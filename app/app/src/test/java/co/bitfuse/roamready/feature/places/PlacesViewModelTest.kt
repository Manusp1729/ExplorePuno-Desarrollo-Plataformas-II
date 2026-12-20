package co.bitfuse.roamready.feature.places

import androidx.lifecycle.SavedStateHandle
import co.bitfuse.roamready.core.common.time.RelativeTimeFormatter
import co.bitfuse.roamready.core.testing.FakeCityRepository
import co.bitfuse.roamready.core.testing.FakeClock
import co.bitfuse.roamready.core.testing.FakePlaceRepository
import co.bitfuse.roamready.core.testing.FakeSavedPlaceRepository
import co.bitfuse.roamready.core.testing.FakeSyncRepository
import co.bitfuse.roamready.core.testing.MainDispatcherRule
import co.bitfuse.roamready.core.testing.cachedCity
import co.bitfuse.roamready.core.testing.cachedPlace
import co.bitfuse.roamready.domain.model.PlaceCategory
import co.bitfuse.roamready.domain.usecase.city.ObserveCityDetailUseCase
import co.bitfuse.roamready.domain.usecase.place.FilterPlacesUseCase
import co.bitfuse.roamready.domain.usecase.place.ObservePlacesUseCase
import co.bitfuse.roamready.domain.usecase.place.RefreshPlacesUseCase
import co.bitfuse.roamready.domain.usecase.place.SavePlaceUseCase
import co.bitfuse.roamready.domain.usecase.place.SearchPlacesUseCase
import co.bitfuse.roamready.domain.usecase.place.UnsavePlaceUseCase
import co.bitfuse.roamready.domain.usecase.sync.ObserveSyncStateUseCase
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
