package pe.edu.unap.explorepuno.feature.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import pe.edu.unap.explorepuno.core.common.time.RelativeTimeFormatter
import pe.edu.unap.explorepuno.domain.usecase.city.ObserveCitiesUseCase
import pe.edu.unap.explorepuno.domain.usecase.city.RefreshCitiesUseCase
import pe.edu.unap.explorepuno.domain.usecase.city.SearchCitiesUseCase
import pe.edu.unap.explorepuno.domain.usecase.sync.ObserveSyncStateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ExploreViewModel @Inject constructor(
    observeCities: ObserveCitiesUseCase,
    observeSyncState: ObserveSyncStateUseCase,
    private val refreshCities: RefreshCitiesUseCase,
    private val searchCities: SearchCitiesUseCase,
    private val timeFormatter: RelativeTimeFormatter,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ExploreUiState> = combine(
        observeCities(),
        observeSyncState(),
        query,
        isRefreshing,
        errorMessage,
    ) { cities, syncState, currentQuery, refreshing, error ->
        ExploreUiState(
            isLoading = false,
            isRefreshing = refreshing,
            query = currentQuery,
            cities = searchCities(cities, currentQuery).map { city ->
                city.toUiModel(timeFormatter.format(city.lastUpdated))
            },
            isOnline = syncState.isOnline,
            cacheStatus = syncState.cacheStatus,
            lastSyncText = syncState.lastSuccessfulSync?.let(timeFormatter::format),
            errorMessage = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExploreUiState(),
    )

    fun onSearchQueryChanged(value: String) {
        query.value = value
    }

    fun refresh() {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            errorMessage.value = null
            refreshCities().onFailure { errorMessage.value = it.toUserMessage() }
            isRefreshing.value = false
        }
    }

    fun dismissError() {
        errorMessage.value = null
    }

    private fun Throwable.toUserMessage(): String =
        message?.takeIf { it.isNotBlank() } ?: "No se pudieron actualizar las ciudades. Las guías descargadas siguen disponibles."
}
