package pe.edu.unap.explorepuno.feature.administracion

import androidx.lifecycle.ViewModel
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
import pe.edu.unap.explorepuno.domain.model.AdminReview
import pe.edu.unap.explorepuno.domain.model.AdminUser
import pe.edu.unap.explorepuno.domain.model.AdminValidation
import pe.edu.unap.explorepuno.domain.model.PendingChangeRequest
import pe.edu.unap.explorepuno.domain.model.PlaceStatus
import pe.edu.unap.explorepuno.domain.model.PlaceType
import pe.edu.unap.explorepuno.domain.model.ReviewFilter
import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.domain.repository.AdminRepository

/**
 * Lo común a las cuatro pestañas: una lista, un aviso de lo último que pasó y el id de la fila
 * que se está guardando (para desactivar sus botones mientras tanto).
 */
abstract class AdminTabViewModel<T> : ViewModel() {
    private val _items = MutableStateFlow<UiState<List<T>>>(UiState.Loading)
    val items: StateFlow<UiState<List<T>>> = _items.asStateFlow()

    private val _busyId = MutableStateFlow<Int?>(null)
    val busyId: StateFlow<Int?> = _busyId.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    protected abstract val emptyTitle: String
    protected abstract val emptyMessage: String
    protected abstract suspend fun fetch(): Result<List<T>>

    fun load() {
        _items.value = UiState.Loading
        viewModelScope.launch { _items.value = fetch().toUiState(emptyTitle, emptyMessage) }
    }

    /** Al volver a la pestaña se relee: otro administrador o un responsable pudo cambiar algo. */
    open fun refresh() {
        if (_items.value !is UiState.Loading) load()
    }

    fun clearMessage() {
        _message.value = null
    }

    protected fun showMessage(text: String) {
        _message.value = text
    }

    /**
     * Ejecuta una acción sobre la fila [id]; si sale bien muestra [done] y vuelve a leer la lista,
     * si falla muestra el mensaje del servidor (por ejemplo, el 409 al quitarse el propio rol).
     */
    protected fun act(id: Int, done: String, block: suspend () -> Result<*>) {
        if (_busyId.value != null) return
        _busyId.value = id
        viewModelScope.launch {
            block().fold(
                onSuccess = {
                    _message.value = done
                    _items.value = fetch().toUiState(emptyTitle, emptyMessage)
                },
                onFailure = { error -> _message.value = error.message ?: "No se pudo completar la acción." },
            )
            _busyId.value = null
        }
    }
}

/** Diálogo que pide un motivo antes de ocultar una reseña o rechazar una solicitud. */
data class ReasonDialog(val targetId: Int, val title: String, val reason: String = "", val error: String? = null)

// ---------------------------------------------------------------- Usuarios

@HiltViewModel
class AdminUsersViewModel @Inject constructor(private val repo: AdminRepository) : AdminTabViewModel<AdminUser>() {
    override val emptyTitle = "Sin usuarios"
    override val emptyMessage = "Ningún usuario coincide con la búsqueda."

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    /** Fila cuyo rol se está eligiendo. */
    private val _roleFor = MutableStateFlow<AdminUser?>(null)
    val roleFor: StateFlow<AdminUser?> = _roleFor.asStateFlow()

    /** Fila a la que se le va a generar clave temporal (pide confirmación). */
    private val _confirmReset = MutableStateFlow<AdminUser?>(null)
    val confirmReset: StateFlow<AdminUser?> = _confirmReset.asStateFlow()

    /** Clave generada: se muestra una sola vez para dictársela al usuario. */
    private val _temporaryPassword = MutableStateFlow<Pair<AdminUser, String>?>(null)
    val temporaryPassword: StateFlow<Pair<AdminUser, String>?> = _temporaryPassword.asStateFlow()

    init {
        load()
    }

    override suspend fun fetch() = repo.users(_query.value)

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun openRole(user: AdminUser) {
        _roleFor.value = user
    }

    fun dismissRole() {
        _roleFor.value = null
    }

    fun changeRole(role: Role) {
        val user = _roleFor.value ?: return
        _roleFor.value = null
        if (role == user.role) return
        act(user.id, "${user.name} ahora es ${role.label.lowercase()}.") { repo.updateUser(user.id, role = role) }
    }

    fun toggleActive(user: AdminUser) {
        val done = if (user.isActive) "Cuenta de ${user.name} desactivada." else "Cuenta de ${user.name} activada."
        act(user.id, done) { repo.updateUser(user.id, active = !user.isActive) }
    }

    fun askTemporaryPassword(user: AdminUser) {
        _confirmReset.value = user
    }

    fun dismissReset() {
        _confirmReset.value = null
    }

    fun generateTemporaryPassword() {
        val user = _confirmReset.value ?: return
        _confirmReset.value = null
        act(user.id, "Clave temporal generada para ${user.name}.") {
            repo.temporaryPassword(user.id).onSuccess { _temporaryPassword.value = user to it }
        }
    }

    fun dismissTemporaryPassword() {
        _temporaryPassword.value = null
    }
}

// ---------------------------------------------------------------- Moderación de reseñas

@HiltViewModel
class AdminReviewsViewModel @Inject constructor(private val repo: AdminRepository) : AdminTabViewModel<AdminReview>() {
    override val emptyTitle = "Sin reseñas"
    override val emptyMessage = "No hay reseñas con este filtro."

    private val _filter = MutableStateFlow(ReviewFilter.ALL)
    val filter: StateFlow<ReviewFilter> = _filter.asStateFlow()

    private val _dialog = MutableStateFlow<ReasonDialog?>(null)
    val dialog: StateFlow<ReasonDialog?> = _dialog.asStateFlow()

    init {
        load()
    }

    override suspend fun fetch() = repo.reviews(_filter.value)

    fun setFilter(value: ReviewFilter) {
        if (value == _filter.value) return
        _filter.value = value
        load()
    }

    fun askHide(review: AdminReview) {
        _dialog.value = ReasonDialog(review.id, "Ocultar la reseña de ${review.author}")
    }

    fun onReasonChange(value: String) {
        _dialog.update { it?.copy(reason = value, error = null) }
    }

    fun dismissDialog() {
        _dialog.value = null
    }

    fun confirmHide() {
        val dialog = _dialog.value ?: return
        AdminValidation.reason(dialog.reason)?.let { error ->
            _dialog.value = dialog.copy(error = error)
            return
        }
        _dialog.value = null
        act(dialog.targetId, "Reseña oculta. El autor verá el motivo.") {
            repo.moderateReview(dialog.targetId, hide = true, reason = dialog.reason)
        }
    }

    fun show(review: AdminReview) {
        act(review.id, "La reseña vuelve a ser visible.") { repo.moderateReview(review.id, hide = false) }
    }
}

// ---------------------------------------------------------------- Solicitudes de responsables

@HiltViewModel
class AdminRequestsViewModel @Inject constructor(private val repo: AdminRepository) : AdminTabViewModel<PendingChangeRequest>() {
    override val emptyTitle = "Sin solicitudes pendientes"
    override val emptyMessage = "Cuando un responsable proponga un cambio a su negocio aparecerá aquí."

    private val _dialog = MutableStateFlow<ReasonDialog?>(null)
    val dialog: StateFlow<ReasonDialog?> = _dialog.asStateFlow()

    init {
        load()
    }

    override suspend fun fetch() = repo.pendingRequests()

    fun approve(request: PendingChangeRequest) {
        act(request.id, "Cambios aplicados a ${request.placeName}.") { repo.reviewRequest(request.id, approve = true) }
    }

    fun askReject(request: PendingChangeRequest) {
        _dialog.value = ReasonDialog(request.id, "Rechazar la solicitud de ${request.placeName}")
    }

    fun onReasonChange(value: String) {
        _dialog.update { it?.copy(reason = value, error = null) }
    }

    fun dismissDialog() {
        _dialog.value = null
    }

    fun confirmReject() {
        val dialog = _dialog.value ?: return
        AdminValidation.reason(dialog.reason)?.let { error ->
            _dialog.value = dialog.copy(error = error)
            return
        }
        _dialog.value = null
        act(dialog.targetId, "Solicitud rechazada. El responsable verá el motivo.") {
            repo.reviewRequest(dialog.targetId, approve = false, reason = dialog.reason)
        }
    }
}

// ---------------------------------------------------------------- Catálogo y categorías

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
