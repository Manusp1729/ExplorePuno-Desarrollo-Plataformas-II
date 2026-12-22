package pe.edu.unap.explorepuno.feature.autenticacion

import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.core.testing.FakeAuthRepository
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.domain.model.User
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val user = User(2, "Turista Demo", "turista@explorepuno.pe", Role.USUARIO, false)

    @Test
    fun `no llama al servidor si el formulario es invalido`() = runTest {
        val repository = FakeAuthRepository()
        val viewModel = LoginViewModel(repository)

        viewModel.onEmailChange("no-es-correo")
        viewModel.submit()
        advanceUntilIdle()

        assertEquals("El correo no tiene un formato válido", viewModel.uiState.value.emailError)
        assertEquals("Ingresa tu contraseña", viewModel.uiState.value.passwordError)
        assertEquals(0, repository.loginCalls)
    }

    @Test
    fun `login correcto entrega el usuario para navegar`() = runTest {
        val viewModel = LoginViewModel(FakeAuthRepository(loginResult = Result.success(user)))
        viewModel.onEmailChange("turista@explorepuno.pe")
        viewModel.onPasswordChange("ExplorePuno2026")
        viewModel.submit()
        advanceUntilIdle()

        assertEquals(user, viewModel.uiState.value.signedInUser)
        assertEquals("", viewModel.uiState.value.password)
        viewModel.onNavigated()
        assertNull(viewModel.uiState.value.signedInUser)
    }

    @Test
    fun `credenciales incorrectas muestran el mensaje y no navegan`() = runTest {
        val error = ApiException.Http(401, "NO_AUTENTICADO", "Correo o contraseña incorrectos")
        val viewModel = LoginViewModel(FakeAuthRepository(loginResult = Result.failure(error)))
        viewModel.onEmailChange("turista@explorepuno.pe")
        viewModel.onPasswordChange("equivocada")
        viewModel.submit()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Correo o contraseña incorrectos", state.error)
        assertFalse(state.isLoading)
        assertNull(state.signedInUser)
    }
}
