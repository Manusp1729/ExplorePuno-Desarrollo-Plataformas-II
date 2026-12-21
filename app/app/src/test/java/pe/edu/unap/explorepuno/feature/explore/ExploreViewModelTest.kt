package pe.edu.unap.explorepuno.feature.explore

import pe.edu.unap.explorepuno.core.common.time.RelativeTimeFormatter
import pe.edu.unap.explorepuno.core.testing.FakeCityRepository
import pe.edu.unap.explorepuno.core.testing.FakeClock
import pe.edu.unap.explorepuno.core.testing.FakeSyncRepository
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.core.testing.cachedCity
import pe.edu.unap.explorepuno.core.testing.syncState
import pe.edu.unap.explorepuno.domain.usecase.city.ObserveCitiesUseCase
import pe.edu.unap.explorepuno.domain.usecase.city.RefreshCitiesUseCase
import pe.edu.unap.explorepuno.domain.usecase.city.SearchCitiesUseCase
import pe.edu.unap.explorepuno.domain.usecase.sync.ObserveSyncStateUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExploreViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private lateinit var cityRepository: FakeCityRepository
    private lateinit var syncRepository: FakeSyncRepository

    @Before
    fun setUp() {
        cityRepository = FakeCityRepository()
        syncRepository = FakeSyncRepository()
    }

    @Test
    fun `cached cities produce success state`() = runTest {
        cityRepository.cities.value = listOf(cachedCity())
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals("Lisbon", viewModel.uiState.value.cities.single().name)
        assertEquals("Justo ahora", viewModel.uiState.value.cities.single().lastUpdatedText)
    }

    @Test
    fun `refresh exposes progress and preserves cached data`() = runTest {
        cityRepository.cities.value = listOf(cachedCity())
        cityRepository.refreshGate = CompletableDeferred()
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        runCurrent()

        viewModel.refresh()
        runCurrent()
        assertTrue(viewModel.uiState.value.isRefreshing)
        assertEquals(1, viewModel.uiState.value.cities.size)

        cityRepository.refreshGate?.complete(Unit)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isRefreshing)
        assertEquals(1, cityRepository.refreshCalls)
    }

    @Test
    fun `offline state keeps cached cities visible`() = runTest {
        cityRepository.cities.value = listOf(cachedCity())
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        syncRepository.state.value = syncState(isOnline = false)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isOnline)
        assertEquals("Lisbon", viewModel.uiState.value.cities.single().name)
    }

    @Test
    fun `refresh failure reports error without removing cache`() = runTest {
        cityRepository.cities.value = listOf(cachedCity())
        cityRepository.refreshResult = Result.failure(IllegalStateException("Network down"))
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        runCurrent()

        viewModel.refresh()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorMessage)
        assertEquals(1, viewModel.uiState.value.cities.size)
    }

    private fun createViewModel() = ExploreViewModel(
        observeCities = ObserveCitiesUseCase(cityRepository),
        observeSyncState = ObserveSyncStateUseCase(syncRepository),
        refreshCities = RefreshCitiesUseCase(cityRepository),
        searchCities = SearchCitiesUseCase(),
        timeFormatter = RelativeTimeFormatter(FakeClock()),
    )
}
