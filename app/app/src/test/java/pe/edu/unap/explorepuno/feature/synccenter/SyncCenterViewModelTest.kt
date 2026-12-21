package pe.edu.unap.explorepuno.feature.synccenter

import app.cash.turbine.test
import pe.edu.unap.explorepuno.core.common.time.RelativeTimeFormatter
import pe.edu.unap.explorepuno.core.testing.FakeClock
import pe.edu.unap.explorepuno.core.testing.FakeSyncRepository
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.domain.model.SyncLog
import pe.edu.unap.explorepuno.domain.usecase.sync.ClearCacheUseCase
import pe.edu.unap.explorepuno.domain.usecase.sync.ObserveSyncLogsUseCase
import pe.edu.unap.explorepuno.domain.usecase.sync.ObserveSyncStateUseCase
import pe.edu.unap.explorepuno.domain.usecase.sync.SyncAllUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SyncCenterViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `sync success emits effect and maps logs`() = runTest {
        val repository = FakeSyncRepository().apply {
            logs.value = listOf(SyncLog(1, 9_000L, "SYNC_ALL", true, "Cached demo data"))
        }
        val viewModel = createViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        advanceUntilIdle()
        assertEquals("Sync all", viewModel.uiState.value.logs.single().operation)

        viewModel.effects.test {
            viewModel.syncNow()
            assertEquals(SyncCenterEffect.ShowSnackbar("Sincronización completa"), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(1, repository.syncCalls)
    }

    @Test
    fun `sync failure updates state and emits effect`() = runTest {
        val repository = FakeSyncRepository().apply {
            syncResult = Result.failure(IllegalStateException("Network unavailable"))
        }
        val viewModel = createViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        viewModel.effects.test {
            viewModel.syncNow()
            assertEquals(SyncCenterEffect.ShowSnackbar("Network unavailable"), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `confirmed clear cache delegates and emits effect`() = runTest {
        val repository = FakeSyncRepository()
        val viewModel = createViewModel(repository)

        viewModel.effects.test {
            viewModel.requestClearCache()
            viewModel.confirmClearCache()
            assertEquals(
                SyncCenterEffect.ShowSnackbar("Caché borrada; tus lugares guardados se conservan"),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(1, repository.clearCalls)
    }

    private fun createViewModel(repository: FakeSyncRepository) = SyncCenterViewModel(
        observeSyncState = ObserveSyncStateUseCase(repository),
        observeSyncLogs = ObserveSyncLogsUseCase(repository),
        syncAll = SyncAllUseCase(repository),
        clearCache = ClearCacheUseCase(repository),
        timeFormatter = RelativeTimeFormatter(FakeClock()),
    )
}
