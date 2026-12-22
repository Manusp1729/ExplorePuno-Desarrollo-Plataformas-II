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
class RegisterViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val user = User(5, "Lucía Mamani", "lucia@correo.pe", Role.USUARIO, false)

    private fun RegisterViewModel.fill(password: String = "Titicaca2026", confirmation: String = password) {
        onNameChange("Lucía Mamani")
        onEmailChange("lucia@correo.pe")
        onPasswordChange(password)
        onConfirmationChange(confirmation)
    }

    @Test
    fun `valida todos los campos antes de llamar al servidor`() = runTest {
        val repository = FakeAuthRepository()
        val viewModel = RegisterViewModel(repository)
        viewModel.onNameChange("L")
        viewModel.onEmailChange("lucia")
        viewModel.onPasswordChange("corta")
        viewModel.onConfirmationChange("otra")
        viewModel.submit()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("El nombre debe tener al menos 2 caracteres", state.nameError)
        assertEquals("El correo no tiene un formato válido", state.emailError)
        assertEquals("La contraseña debe tener al menos 8 caracteres", state.passwordError)
        assertEquals("Las contraseñas no coinciden", state.confirmationError)
        assertEquals(0, repository.registerCalls)
    }

    @Test
    fun `registro correcto entrega el usuario para navegar`() = runTest {
        val viewModel = RegisterViewModel(FakeAuthRepository(registerResult = Result.success(user)))
        viewModel.fill()
        viewModel.submit()
        advanceUntilIdle()
        assertEquals(user, viewModel.uiState.value.registeredUser)
    }

    @Test
    fun `correo repetido se marca en el campo correo`() = runTest {
        val error = ApiException.Http(409, "CORREO_REGISTRADO", "Ya existe una cuenta con ese correo")
        val viewModel = RegisterViewModel(FakeAuthRepository(registerResult = Result.failure(error)))
        viewModel.fill()
        viewModel.submit()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Ya existe una cuenta con ese correo", state.emailError)
        assertNull(state.registeredUser)
        assertFalse(state.isLoading)
    }

    @Test
    fun `sin red muestra el mensaje y deja reintentar (CA-09)`() = runTest {
        val repository = FakeAuthRepository(registerResult = Result.failure(ApiException.Network()))
        val viewModel = RegisterViewModel(repository)
        viewModel.fill()
        viewModel.submit()
        advanceUntilIdle()

        assertEquals(ApiException.Network().message, viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)

        repository.registerResult = Result.success(user)
        viewModel.submit()
        advanceUntilIdle()
        assertEquals(user, viewModel.uiState.value.registeredUser)
        assertEquals(2, repository.registerCalls)
    }
}
