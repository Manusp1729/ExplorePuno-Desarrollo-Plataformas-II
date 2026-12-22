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

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    /** Mensaje general, por ejemplo "Correo o contraseña incorrectos" o "sin conexión". */
    val error: String? = null,
    val isLoading: Boolean = false,
    /** Se llena al entrar; la pantalla navega y llama a [LoginViewModel.onNavigated]. */
    val signedInUser: User? = null,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val state = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = state.asStateFlow()

    fun onEmailChange(value: String) = state.update { it.copy(email = value, emailError = null, error = null) }

    fun onPasswordChange(value: String) = state.update { it.copy(password = value, passwordError = null, error = null) }

    fun submit() {
        val current = state.value
        if (current.isLoading) return
        val emailError = AuthValidation.email(current.email)
        val passwordError = AuthValidation.passwordPresent(current.password)
        if (emailError != null || passwordError != null) {
            state.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }
        state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            authRepository.login(current.email, current.password)
                .onSuccess { user -> state.update { it.copy(isLoading = false, password = "", signedInUser = user) } }
                .onFailure { error ->
                    val fields = (error as? ApiException.Http)?.fieldErrors.orEmpty()
                    state.update {
                        it.copy(
                            isLoading = false,
                            emailError = fields.forField("correo"),
                            passwordError = fields.forField("clave"),
                            error = error.message,
                        )
                    }
                }
        }
    }

    fun onNavigated() = state.update { it.copy(signedInUser = null) }
}
