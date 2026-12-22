package pe.edu.unap.explorepuno.feature.administracion

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.core.ui.toUiState
import pe.edu.unap.explorepuno.domain.model.AdminCategory
import pe.edu.unap.explorepuno.domain.model.AdminPlace
import pe.edu.unap.explorepuno.domain.model.AdminValidation
import pe.edu.unap.explorepuno.domain.model.PlaceStatus
import pe.edu.unap.explorepuno.domain.model.PlaceType
import pe.edu.unap.explorepuno.domain.repository.AdminRepository
data class NewCategoryForm(
    val name: String = "",
    val type: PlaceType = PlaceType.ATRACTIVO,
    val error: String? = null,
)

@HiltViewModel
class AdminCatalogViewModel @Inject constructor(private val repo: AdminRepository) : AdminTabViewModel<AdminPlace>() {
    override val emptyTitle = "Sin lugares"
    override val emptyMessage = "Todavía no hay lugares en el catálogo."

    private val _categories = MutableStateFlow<UiState<List<AdminCategory>>>(UiState.Loading)
    val categories: StateFlow<UiState<List<AdminCategory>>> = _categories.asStateFlow()

    private val _form = MutableStateFlow<NewCategoryForm?>(null)
    val form: StateFlow<NewCategoryForm?> = _form.asStateFlow()

    init {
        load()
        loadCategories()
    }

    override suspend fun fetch() = repo.places()

    override fun refresh() {
        super.refresh()
        if (_categories.value !is UiState.Loading) loadCategories()
    }

    fun loadCategories() {
        _categories.value = UiState.Loading
        viewModelScope.launch {
            _categories.value = repo.categories().toUiState("Sin categorías", "Crea la primera categoría.")
        }
    }

    /** Publicado ↔ oculto. Un borrador se publica. */
    fun togglePublished(place: AdminPlace) {
        val next = if (place.status == PlaceStatus.PUBLICADO) PlaceStatus.OCULTO else PlaceStatus.PUBLICADO
        val done = if (next == PlaceStatus.PUBLICADO) "${place.name} ya se ve en Explorar." else "${place.name} dejó de verse en Explorar."
        act(place.id, done) { repo.setPlaceStatus(place.id, next) }
    }

    fun toggleCategory(category: AdminCategory) {
        val done = if (category.isActive) "Categoría ${category.name} desactivada." else "Categoría ${category.name} activada."
        // Ids negativos: las categorías comparten el indicador de "guardando" con los lugares.
        act(-category.id, done) {
            repo.setCategoryActive(category.id, !category.isActive).onSuccess { loadCategories() }
        }
    }

    fun openForm() {
        _form.value = NewCategoryForm()
    }

    fun onNameChange(value: String) {
        _form.update { it?.copy(name = value, error = null) }
    }

    fun onTypeChange(value: PlaceType) {
        _form.update { it?.copy(type = value) }
    }

    fun dismissForm() {
        _form.value = null
    }

    fun createCategory() {
        val form = _form.value ?: return
        AdminValidation.categoryName(form.name)?.let { error ->
            _form.value = form.copy(error = error)
            return
        }
        viewModelScope.launch {
            repo.createCategory(form.name, form.type).fold(
                onSuccess = { created ->
                    _form.value = null
                    showMessage("Categoría ${created.name} creada.")
                    loadCategories()
                },
                // El 409 CATEGORIA_REPETIDA y los errores de campo se quedan en el formulario.
                onFailure = { error -> _form.value = form.copy(error = error.message) },
            )
        }
    }
}
