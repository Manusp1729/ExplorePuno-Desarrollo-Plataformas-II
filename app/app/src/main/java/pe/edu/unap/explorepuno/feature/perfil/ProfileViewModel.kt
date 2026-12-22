package pe.edu.unap.explorepuno.feature.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.repository.AuthRepository
import pe.edu.unap.explorepuno.feature.autenticacion.AuthValidation
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditNameState(
    val name: String,
    val error: String? = null,
    val isSaving: Boolean = false,
)

data class ChangePasswordState(
    val current: String = "",
    val new: String = "",
    val confirmation: String = "",
    val currentError: String? = null,
    val newError: String? = null,
    val confirmationError: String? = null,
    val error: String? = null,
    val isSaving: Boolean = false,
)

data class ProfileUiState(
    val session: SessionState = SessionState.Loading,
    val editName: EditNameState? = null,
    val changePassword: ChangePasswordState? = null,
    /** Aviso breve de éxito, por ejemplo "Nombre actualizado". */
    val message: String? = null,
    val isLoggingOut: Boolean = false,
)

private data class ProfileForm(
    val editName: EditNameState? = null,
    val changePassword: ChangePasswordState? = null,
    val message: String? = null,
    val isLoggingOut: Boolean = false,
)

/** P-03 Perfil: versión visitante y versión con sesión. */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val form = MutableStateFlow(ProfileForm())

    val uiState: StateFlow<ProfileUiState> = combine(authRepository.session, form) { session, current ->
        // Si la sesión venció mientras un diálogo estaba abierto, los diálogos ya no aplican.
        val signedIn = session is SessionState.SignedIn
        ProfileUiState(
            session = session,
            editName = current.editName.takeIf { signedIn },
            changePassword = current.changePassword.takeIf { signedIn },
            message = current.message,
            isLoggingOut = current.isLoggingOut,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    init {
        // Trae los datos actuales del servidor (por ejemplo, un rol cambiado por el admin).
        viewModelScope.launch {
            if (authRepository.session.value is SessionState.SignedIn) authRepository.refreshProfile()
        }
    }

    fun openEditName() {
        val user = (authRepository.session.value as? SessionState.SignedIn)?.user ?: return
        form.update { it.copy(editName = EditNameState(name = user.name), message = null) }
    }

    fun onNameChange(value: String) = form.update { f ->
        f.copy(editName = f.editName?.copy(name = value, error = null))
    }

    fun dismissEditName() = form.update { it.copy(editName = null) }

    fun saveName() {
        val edit = form.value.editName ?: return
        if (edit.isSaving) return
        AuthValidation.name(edit.name)?.let { error ->
            form.update { it.copy(editName = edit.copy(error = error)) }
            return
        }
        form.update { it.copy(editName = edit.copy(isSaving = true, error = null)) }
        viewModelScope.launch {
            authRepository.updateName(edit.name)
                .onSuccess { form.update { it.copy(editName = null, message = "Nombre actualizado") } }
                .onFailure { error ->
                    val field = (error as? ApiException.Http)?.fieldErrors?.get("nombre")
                    form.update { it.copy(editName = edit.copy(isSaving = false, error = field ?: error.message)) }
                }
        }
    }

    fun openChangePassword() = form.update { it.copy(changePassword = ChangePasswordState(), message = null) }

    fun dismissChangePassword() = form.update { it.copy(changePassword = null) }

    fun onCurrentPasswordChange(value: String) = updatePassword { it.copy(current = value, currentError = null, error = null) }
    fun onNewPasswordChange(value: String) = updatePassword { it.copy(new = value, newError = null, error = null) }
    fun onConfirmationChange(value: String) =
        updatePassword { it.copy(confirmation = value, confirmationError = null, error = null) }

    fun savePassword() {
        val change = form.value.changePassword ?: return
        if (change.isSaving) return
        val validated = change.copy(
            currentError = AuthValidation.passwordPresent(change.current),
            newError = AuthValidation.newPassword(change.new)
                ?: if (change.new == change.current) "La contraseña nueva debe ser distinta de la actual" else null,
            confirmationError = AuthValidation.confirmation(change.new, change.confirmation),
        )
        if (listOf(validated.currentError, validated.newError, validated.confirmationError).any { it != null }) {
            updatePassword { validated }
            return
        }
        updatePassword { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            authRepository.changePassword(change.current, change.new)
                .onSuccess { form.update { it.copy(changePassword = null, message = "Contraseña actualizada") } }
                .onFailure { error ->
                    val fields = (error as? ApiException.Http)?.fieldErrors.orEmpty()
                    updatePassword {
                        it.copy(
                            isSaving = false,
                            currentError = fields["claveActual"],
                            newError = fields["claveNueva"],
                            error = if (fields.isEmpty()) error.message else null,
                        )
                    }
                }
        }
    }

    fun logout() {
        if (form.value.isLoggingOut) return
        form.update { it.copy(isLoggingOut = true) }
        viewModelScope.launch {
            authRepository.logout()
            form.value = ProfileForm()
        }
    }

    fun clearMessage() = form.update { it.copy(message = null) }

    private fun updatePassword(transform: (ChangePasswordState) -> ChangePasswordState) = form.update { f ->
        f.copy(changePassword = f.changePassword?.let(transform))
    }
}
