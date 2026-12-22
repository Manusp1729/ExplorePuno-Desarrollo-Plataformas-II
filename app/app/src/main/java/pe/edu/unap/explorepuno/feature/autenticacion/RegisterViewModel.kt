package pe.edu.unap.explorepuno.feature.autenticacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.domain.model.User
import pe.edu.unap.explorepuno.domain.repository.AuthRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmation: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmationError: String? = null,
    val error: String? = null,
    val isLoading: Boolean = false,
    val registeredUser: User? = null,
)

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val state = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = state.asStateFlow()

    fun onNameChange(value: String) = state.update { it.copy(name = value, nameError = null, error = null) }
    fun onEmailChange(value: String) = state.update { it.copy(email = value, emailError = null, error = null) }
    fun onPasswordChange(value: String) = state.update { it.copy(password = value, passwordError = null, error = null) }
    fun onConfirmationChange(value: String) =
        state.update { it.copy(confirmation = value, confirmationError = null, error = null) }

    fun submit() {
        val current = state.value
        if (current.isLoading) return
        val validated = current.copy(
            nameError = AuthValidation.name(current.name),
            emailError = AuthValidation.email(current.email),
            passwordError = AuthValidation.newPassword(current.password),
            confirmationError = AuthValidation.confirmation(current.password, current.confirmation),
        )
        val hasErrors = listOf(
            validated.nameError,
            validated.emailError,
            validated.passwordError,
            validated.confirmationError,
        ).any { it != null }
        if (hasErrors) {
            state.value = validated
            return
        }
        state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            authRepository.register(current.name, current.email, current.password)
                .onSuccess { user -> state.update { it.copy(isLoading = false, registeredUser = user) } }
                .onFailure { error ->
                    val http = error as? ApiException.Http
                    val fields = http?.fieldErrors.orEmpty()
                    state.update {
                        it.copy(
                            isLoading = false,
                            nameError = fields.forField("nombre"),
                            emailError = fields.forField("correo")
                                ?: if (http?.codigo == "CORREO_REGISTRADO") http?.message else null,
                            passwordError = fields.forField("clave"),
                            error = error.message,
                        )
                    }
                }
        }
    }

    fun onNavigated() = state.update { it.copy(registeredUser = null) }
}
