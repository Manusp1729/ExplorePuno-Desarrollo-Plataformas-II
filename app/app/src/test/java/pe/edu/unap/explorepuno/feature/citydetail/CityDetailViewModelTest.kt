package pe.edu.unap.explorepuno.feature.citydetail

import androidx.lifecycle.SavedStateHandle
import pe.edu.unap.explorepuno.core.common.time.RelativeTimeFormatter
import pe.edu.unap.explorepuno.core.testing.FakeCityRepository
import pe.edu.unap.explorepuno.core.testing.FakeClock
import pe.edu.unap.explorepuno.core.testing.FakePlaceRepository
import pe.edu.unap.explorepuno.core.testing.FakeSyncRepository
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.core.testing.cachedCity
import pe.edu.unap.explorepuno.core.testing.cachedPlace
import pe.edu.unap.explorepuno.domain.usecase.city.ObserveCityDetailUseCase
import pe.edu.unap.explorepuno.domain.usecase.city.RefreshCityUseCase
import pe.edu.unap.explorepuno.domain.usecase.place.ObservePopularPlacesUseCase
import pe.edu.unap.explorepuno.domain.usecase.sync.ObserveSyncStateUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CityDetailViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `cached city and places produce offline-ready detail state`() = runTest {
        val cityRepository = FakeCityRepository().apply { cities.value = listOf(cachedCity()) }
        val placeRepository = FakePlaceRepository().apply { places.value = listOf(cachedPlace()) }
        val syncRepository = FakeSyncRepository()
        val viewModel = CityDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf("cityId" to "lisbon")),
            observeCityDetail = ObserveCityDetailUseCase(cityRepository),
            observePopularPlaces = ObservePopularPlacesUseCase(placeRepository),
            observeSyncState = ObserveSyncStateUseCase(syncRepository),
            refreshCity = RefreshCityUseCase(cityRepository),
            timeFormatter = RelativeTimeFormatter(FakeClock()),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals("Lisbon", viewModel.uiState.value.city?.name)
        assertEquals("Belém Tower", viewModel.uiState.value.popularPlaces.single().name)
    }
}
