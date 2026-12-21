package pe.edu.unap.explorepuno.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import pe.edu.unap.explorepuno.domain.model.AppSettings
import pe.edu.unap.explorepuno.domain.usecase.settings.ObserveSettingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Activity-scoped settings keep the Material theme reactive to DataStore updates. */
@HiltViewModel
class AppSettingsViewModel @Inject constructor(
    observeSettings: ObserveSettingsUseCase,
) : ViewModel() {
    val settings: StateFlow<AppSettings> = observeSettings().stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettings(),
    )
}
