package pe.edu.unap.explorepuno.feature.catalogo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.CatalogFilter
import pe.edu.unap.explorepuno.domain.model.CatalogPlace
import pe.edu.unap.explorepuno.domain.model.Category
import pe.edu.unap.explorepuno.domain.model.PlaceType
import pe.edu.unap.explorepuno.domain.repository.CatalogRepository
import pe.edu.unap.explorepuno.domain.repository.CategoryRepository

data class CatalogUiState(
    val filter: CatalogFilter = CatalogFilter(),
    /** Todas las categorías; la pantalla muestra solo las del tipo elegido. */
    val categories: List<Category> = emptyList(),
    val results: UiState<List<CatalogPlace>> = UiState.Loading,
    val total: Int = 0,
    val hasMore: Boolean = false,
    val isLoadingMore: Boolean = false,
    val loadMoreError: String? = null,
) {
    val visibleCategories: List<Category>
        get() = categories.filter { filter.type == null || it.type.name == filter.type.name }

    val hasActiveFilters: Boolean
        get() = filter.query.isNotBlank() || filter.type != null || filter.categorySlug != null
}

/** Explorar (I2, módulos 2 y 3): búsqueda, filtros por tipo y categoría, y "Cargar más" (CA-01, CA-02). */
@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val catalog: CatalogRepository,
    private val categoryRepository: CategoryRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CatalogUiState())
    val uiState: StateFlow<CatalogUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null
    private var currentPage = 1

    init {
        viewModelScope.launch {
            categoryRepository.observeCategories().collect { list -> _uiState.update { it.copy(categories = list) } }
        }
        // Si falla, se siguen viendo las categorías de la caché y la búsqueda funciona igual.
        viewModelScope.launch { categoryRepository.refreshCategories() }
        search()
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(filter = it.filter.copy(query = value)) }
        // Espera a que la persona deje de escribir para no pedir una página por cada letra.
        search(debounceMillis = SEARCH_DEBOUNCE_MILLIS)
    }

    fun onTypeSelected(type: PlaceType?) {
        _uiState.update { state ->
            // Una categoría de atractivos no tiene sentido con el filtro de negocios: se quita.
            val keepCategory = state.categories
                .firstOrNull { it.slug == state.filter.categorySlug }
                ?.let { type == null || it.type.name == type.name } ?: false
            state.copy(filter = state.filter.copy(type = type, categorySlug = state.filter.categorySlug.takeIf { keepCategory }))
        }
        search()
    }

    fun onCategorySelected(slug: String?) {
        _uiState.update { it.copy(filter = it.filter.copy(categorySlug = slug)) }
        search()
    }

    fun clearFilters() {
        _uiState.update { it.copy(filter = CatalogFilter()) }
        search()
    }

    fun retry() = search()

    fun loadMore() {
        val state = _uiState.value
        if (!state.hasMore || state.isLoadingMore || state.results !is UiState.Success) return
        loadMoreJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, loadMoreError = null) }
            catalog.searchPlaces(state.filter, currentPage + 1).fold(
                onSuccess = { page ->
                    currentPage = page.page
                    _uiState.update { current ->
                        val previous = (current.results as? UiState.Success)?.data.orEmpty()
                        // Si alguien publicó o borró un lugar entre páginas, no se repite ninguno.
                        val merged = (previous + page.places).distinctBy { it.id }
                        current.copy(
                            results = UiState.Success(merged),
                            total = page.total,
                            hasMore = page.hasMore,
                            isLoadingMore = false,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(isLoadingMore = false, loadMoreError = error.message ?: "No se pudieron cargar más lugares.")
                    }
                },
            )
        }
    }

    private fun search(debounceMillis: Long = 0) {
        searchJob?.cancel()
        loadMoreJob?.cancel()
        searchJob = viewModelScope.launch {
            if (debounceMillis > 0) delay(debounceMillis)
            _uiState.update { it.copy(results = UiState.Loading, isLoadingMore = false, loadMoreError = null) }
            val filter = _uiState.value.filter
            catalog.searchPlaces(filter, page = 1).fold(
                onSuccess = { page ->
                    currentPage = page.page
                    _uiState.update { state ->
                        state.copy(
                            results = if (page.places.isEmpty()) emptyState(state) else UiState.Success(page.places),
                            total = page.total,
                            hasMore = page.hasMore,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            results = UiState.Error(error.message ?: "No se pudieron cargar los lugares."),
                            total = 0,
                            hasMore = false,
                        )
                    }
                },
            )
        }
    }

    private fun emptyState(state: CatalogUiState): UiState.Empty = if (state.hasActiveFilters) {
        UiState.Empty("Sin resultados", "No encontramos lugares con esa búsqueda. Prueba con otra palabra o quita los filtros.")
    } else {
        UiState.Empty("Todavía no hay lugares", "El administrador aún no publicó atractivos ni negocios.")
    }

    companion object {
        const val SEARCH_DEBOUNCE_MILLIS = 400L
    }
}
