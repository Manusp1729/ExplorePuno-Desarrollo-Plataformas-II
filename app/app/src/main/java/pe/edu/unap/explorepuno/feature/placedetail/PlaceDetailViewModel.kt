package pe.edu.unap.explorepuno.feature.placedetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.CatalogPlaceDetail
import pe.edu.unap.explorepuno.domain.repository.CatalogRepository

/** Ficha del lugar (I2, RF-05, boceto P-02). Siempre muestra lo último publicado (CA-08). */
@HiltViewModel
class PlaceDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalog: CatalogRepository,
) : ViewModel() {
    private val placeId: Int? = savedStateHandle.get<String>(PLACE_ID_ARG)?.toIntOrNull()

    private val _uiState = MutableStateFlow<UiState<CatalogPlaceDetail>>(UiState.Loading)
    val uiState: StateFlow<UiState<CatalogPlaceDetail>> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val id = placeId
        if (id == null) {
            _uiState.value = UiState.Error("Este lugar no existe o ya no está publicado.")
            return
        }
        _uiState.value = UiState.Loading
        viewModelScope.launch {
            _uiState.value = catalog.getPlace(id).fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "No se pudo abrir la ficha.") },
            )
        }
    }

    companion object {
        const val PLACE_ID_ARG = "placeId"
    }
}
