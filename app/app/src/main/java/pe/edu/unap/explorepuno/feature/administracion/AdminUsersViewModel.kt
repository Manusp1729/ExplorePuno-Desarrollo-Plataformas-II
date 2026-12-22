package pe.edu.unap.explorepuno.feature.administracion

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pe.edu.unap.explorepuno.domain.model.AdminUser
import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.domain.repository.AdminRepository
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
