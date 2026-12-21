package pe.edu.unap.explorepuno.feature.settings

import app.cash.turbine.test
import pe.edu.unap.explorepuno.core.testing.FakeSettingsRepository
import pe.edu.unap.explorepuno.core.testing.FakeSyncRepository
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.domain.usecase.settings.ObserveSettingsUseCase
import pe.edu.unap.explorepuno.domain.usecase.settings.ResetDemoDataUseCase
import pe.edu.unap.explorepuno.domain.usecase.settings.UpdateAutoSyncUseCase
import pe.edu.unap.explorepuno.domain.usecase.settings.UpdateCacheExpirationUseCase
import pe.edu.unap.explorepuno.domain.usecase.settings.UpdateDynamicColorUseCase
import pe.edu.unap.explorepuno.domain.usecase.settings.UpdateThemeUseCase
import pe.edu.unap.explorepuno.domain.usecase.sync.ClearCacheUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `settings mutations update observable state`() = runTest {
        val settings = FakeSettingsRepository()
        val viewModel = createViewModel(settings)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }

        viewModel.setDarkMode(true)
        viewModel.setDynamicColor(false)
        viewModel.setAutoSync(false)
        viewModel.setCacheExpiration(CacheExpirationOption.SEVEN_DAYS.millis)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.darkModeEnabled)
        assertFalse(viewModel.uiState.value.dynamicColorEnabled)
        assertFalse(viewModel.uiState.value.autoSyncEnabled)
        assertEquals(CacheExpirationOption.SEVEN_DAYS.millis, viewModel.uiState.value.cacheExpirationMillis)
    }

    @Test
    fun `clear cache and reset emit confirmation effects`() = runTest {
        val settings = FakeSettingsRepository()
        val sync = FakeSyncRepository()
        val viewModel = createViewModel(settings, sync)

        viewModel.effects.test {
            viewModel.clearDownloadedCache()
            assertEquals(SettingsEffect.ShowSnackbar("Caché descargada borrada"), awaitItem())
            viewModel.requestReset()
            viewModel.confirmReset()
            assertEquals(SettingsEffect.ShowSnackbar("Datos de muestra restablecidos"), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        assertEquals(1, sync.clearCalls)
        assertEquals(1, settings.resetCalls)
    }

    private fun createViewModel(
        settings: FakeSettingsRepository,
        sync: FakeSyncRepository = FakeSyncRepository(),
    ) = SettingsViewModel(
        observeSettings = ObserveSettingsUseCase(settings),
        updateTheme = UpdateThemeUseCase(settings),
        updateDynamicColor = UpdateDynamicColorUseCase(settings),
        updateAutoSync = UpdateAutoSyncUseCase(settings),
        updateCacheExpiration = UpdateCacheExpirationUseCase(settings),
        clearCache = ClearCacheUseCase(sync),
        resetDemoData = ResetDemoDataUseCase(settings),
    )
}
