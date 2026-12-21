package pe.edu.unap.explorepuno.feature.profile

import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.core.testing.FakeAuthRepository
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.model.User
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val user = User(2, "Turista Demo", "turista@explorepuno.pe", Role.USUARIO, false)

    private fun TestScope.createViewModel(repository: FakeAuthRepository): ProfileViewModel {
        val viewModel = ProfileViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        return viewModel
    }

    @Test
    fun `editar el nombre actualiza el perfil y muestra el aviso`() = runTest {
        val repository = FakeAuthRepository(initialSession = SessionState.SignedIn(user))
        val viewModel = createViewModel(repository)
        advanceUntilIdle()

        viewModel.openEditName()
        advanceUntilIdle()
        assertEquals("Turista Demo", viewModel.uiState.value.editName?.name)
        viewModel.onNameChange("  Turista Renombrado ")
        viewModel.saveName()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.editName)
        assertEquals("Nombre actualizado", state.message)
        assertEquals("Turista Renombrado", (state.session as SessionState.SignedIn).user.name)
    }

    @Test
    fun `un nombre invalido no se envia`() = runTest {
        val repository = FakeAuthRepository(
            initialSession = SessionState.SignedIn(user),
            updateNameResult = Result.failure(IllegalStateException("no debía llamarse")),
        )
        val viewModel = createViewModel(repository)
        viewModel.openEditName()
        viewModel.onNameChange(" ")
        viewModel.saveName()
        advanceUntilIdle()
        assertEquals("Ingresa tu nombre", viewModel.uiState.value.editName?.error)
    }

    @Test
    fun `cambiar la clave valida, muestra el error del servidor por campo y luego guarda`() = runTest {
        val repository = FakeAuthRepository(initialSession = SessionState.SignedIn(user.copy(mustChangePassword = true)))
        val viewModel = createViewModel(repository)
        viewModel.openChangePassword()

        viewModel.onCurrentPasswordChange("k7QmPz3hRt")
        viewModel.onNewPasswordChange("corta")
        viewModel.onConfirmationChange("corta")
        viewModel.savePassword()
        advanceUntilIdle()
        assertEquals("La contraseña debe tener al menos 8 caracteres", viewModel.uiState.value.changePassword?.newError)
        assertEquals(0, repository.changePasswordCalls)

        repository.changePasswordResult = Result.failure(
            ApiException.Http(400, "VALIDACION", "La contraseña actual no es correcta", mapOf("claveActual" to "La contraseña actual no es correcta")),
        )
        viewModel.onNewPasswordChange("Uros2026segura")
        viewModel.onConfirmationChange("Uros2026segura")
        viewModel.savePassword()
        advanceUntilIdle()
        assertEquals("La contraseña actual no es correcta", viewModel.uiState.value.changePassword?.currentError)

        repository.changePasswordResult = Result.success(Unit)
        viewModel.savePassword()
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertNull(state.changePassword)
        assertEquals("Contraseña actualizada", state.message)
        assertFalse((state.session as SessionState.SignedIn).user.mustChangePassword)
    }

    @Test
    fun `sin red el dialogo sigue abierto con el mensaje (CA-09)`() = runTest {
        val repository = FakeAuthRepository(
            initialSession = SessionState.SignedIn(user),
            updateNameResult = Result.failure(ApiException.Network()),
        )
        val viewModel = createViewModel(repository)
        viewModel.openEditName()
        viewModel.onNameChange("Otro Nombre")
        viewModel.saveName()
        advanceUntilIdle()

        val edit = viewModel.uiState.value.editName
        assertEquals(ApiException.Network().message, edit?.error)
        assertFalse(edit!!.isSaving)
    }

    @Test
    fun `cerrar sesion vuelve a visitante y si la sesion vence se cierran los dialogos`() = runTest {
        val repository = FakeAuthRepository(initialSession = SessionState.SignedIn(user))
        val viewModel = createViewModel(repository)
        viewModel.openEditName()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.editName != null)

        // El servidor respondió 401 en otra pantalla: la sesión pasa a visitante.
        repository.session.value = SessionState.Guest
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.editName)

        repository.session.value = SessionState.SignedIn(user)
        viewModel.logout()
        advanceUntilIdle()
        assertEquals(SessionState.Guest, viewModel.uiState.value.session)
        assertEquals(1, repository.logoutCalls)
    }
}
