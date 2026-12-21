package pe.edu.unap.explorepuno.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import pe.edu.unap.explorepuno.domain.usecase.settings.ObserveSettingsUseCase
import pe.edu.unap.explorepuno.domain.usecase.settings.ResetDemoDataUseCase
import pe.edu.unap.explorepuno.domain.usecase.settings.UpdateAutoSyncUseCase
import pe.edu.unap.explorepuno.domain.usecase.settings.UpdateCacheExpirationUseCase
import pe.edu.unap.explorepuno.domain.usecase.settings.UpdateDynamicColorUseCase
import pe.edu.unap.explorepuno.domain.usecase.settings.UpdateThemeUseCase
import pe.edu.unap.explorepuno.domain.usecase.sync.ClearCacheUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeSettings: ObserveSettingsUseCase,
    private val updateTheme: UpdateThemeUseCase,
    private val updateDynamicColor: UpdateDynamicColorUseCase,
    private val updateAutoSync: UpdateAutoSyncUseCase,
    private val updateCacheExpiration: UpdateCacheExpirationUseCase,
    private val clearCache: ClearCacheUseCase,
    private val resetDemoData: ResetDemoDataUseCase,
) : ViewModel() {
    private val isWorking = MutableStateFlow(false)
    private val showResetDialog = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val effectChannel = Channel<SettingsEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        observeSettings(),
        isWorking,
        showResetDialog,
        errorMessage,
    ) { settings, working, showDialog, error ->
        SettingsUiState(
            darkModeEnabled = settings.darkModeEnabled,
            dynamicColorEnabled = settings.dynamicColorEnabled,
            autoSyncEnabled = settings.autoSyncEnabled,
            cacheExpirationMillis = settings.cacheExpirationMillis,
            isWorking = working,
            showResetDialog = showDialog,
            errorMessage = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun setDarkMode(enabled: Boolean) = launchMutation { updateTheme(enabled) }
    fun setDynamicColor(enabled: Boolean) = launchMutation { updateDynamicColor(enabled) }
    fun setAutoSync(enabled: Boolean) = launchMutation { updateAutoSync(enabled) }
    fun setCacheExpiration(expirationMillis: Long) = launchMutation {
        updateCacheExpiration(expirationMillis)
    }

    fun clearDownloadedCache() = launchMutation("Caché descargada borrada") { clearCache() }

    fun requestReset() {
        showResetDialog.value = true
    }

    fun cancelReset() {
        showResetDialog.value = false
    }

    fun confirmReset() {
        showResetDialog.value = false
        launchMutation("Datos de muestra restablecidos") { resetDemoData() }
    }

    fun dismissError() {
        errorMessage.value = null
    }

    private fun launchMutation(
        successMessage: String? = null,
        action: suspend () -> Unit,
    ) {
        viewModelScope.launch {
            isWorking.value = true
            errorMessage.value = null
            try {
                action()
                if (successMessage != null) {
                    effectChannel.send(SettingsEffect.ShowSnackbar(successMessage))
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Throwable) {
                val message = throwable.message ?: "No se pudieron guardar los ajustes"
                errorMessage.value = message
                effectChannel.send(SettingsEffect.ShowSnackbar(message))
            } finally {
                isWorking.value = false
            }
        }
    }
}
