package pe.edu.unap.explorepuno.feature.favoritos

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.core.testing.FakeAuthRepository
import pe.edu.unap.explorepuno.core.testing.FakeCommunityRepository
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.model.User

/** Favoritos y la estrella de la ficha (I4, CA-05, RF-09). */
@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = FakeCommunityRepository()
    private val signedIn = SessionState.SignedIn(User(2, "Turista", "turista@explorepuno.pe", Role.USUARIO, false))

    @Test
    fun `sin sesion no se piden favoritos`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = FavoritesViewModel(repo, FakeAuthRepository(SessionState.Guest))
        advanceUntilIdle()
        val state = vm.uiState.value
        assertFalse(state.isSignedIn)
        assertTrue(state.favorites is UiState.Loading)
    }

    @Test
    fun `CA-05 los favoritos vienen del servidor y quitar uno actualiza la lista`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = FavoritesViewModel(repo, FakeAuthRepository(signedIn))
        advanceUntilIdle()
        assertEquals(listOf(1, 2), (vm.uiState.value.favorites as UiState.Success).data.map { it.id })

        var recommendationsRefreshed = 0
        vm.remove(1, onRemoved = { recommendationsRefreshed++ })
        advanceUntilIdle()
        assertEquals(listOf(2), (vm.uiState.value.favorites as UiState.Success).data.map { it.id })
        assertEquals("quitar un favorito actualiza las recomendaciones", 1, recommendationsRefreshed)
        vm.remove(2)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.favorites is UiState.Empty)
    }

    @Test
    fun `al cambiar de cuenta sin red no se ven los favoritos de la anterior`() = runTest(mainDispatcherRule.dispatcher) {
        val auth = FakeAuthRepository(signedIn)
        val vm = FavoriteToggleViewModel(repo, auth)
        advanceUntilIdle()
        assertEquals(setOf(1, 2), vm.uiState.value.favoriteIds)

        auth.session.value = SessionState.Guest
        advanceUntilIdle()
        assertTrue(vm.uiState.value.favoriteIds.isEmpty())

        repo.failNext = ApiException.Network()
        auth.session.value = SessionState.SignedIn(User(3, "Turista Dos", "turista2@explorepuno.pe", Role.USUARIO, false))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.favoriteIds.isEmpty())
    }

    @Test
    fun `al volver a la pestana aparece lo guardado en la ficha y sin red la lista no se pierde`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = FavoritesViewModel(repo, FakeAuthRepository(signedIn))
        advanceUntilIdle()
        repo.setFavorite(9, favorite = true)
        vm.refresh()
        assertTrue("la lista no parpadea mientras se actualiza", vm.uiState.value.favorites is UiState.Success)
        advanceUntilIdle()
        assertEquals(listOf(9, 1, 2), (vm.uiState.value.favorites as UiState.Success).data.map { it.id })

        repo.failNext = ApiException.Network()
        vm.refresh()
        advanceUntilIdle()
        assertEquals(listOf(9, 1, 2), (vm.uiState.value.favorites as UiState.Success).data.map { it.id })
    }

    @Test
    fun `si quitar falla la lista queda igual y se explica`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = FavoritesViewModel(repo, FakeAuthRepository(signedIn))
        advanceUntilIdle()
        repo.failNext = ApiException.Network()
        vm.remove(1)
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.actionError)
        assertEquals(2, (vm.uiState.value.favorites as UiState.Success).data.size)
    }

    @Test
    fun `la estrella de la ficha guarda y quita en el servidor`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = FavoriteToggleViewModel(repo, FakeAuthRepository(signedIn))
        advanceUntilIdle()
        assertEquals(setOf(1, 2), vm.uiState.value.favoriteIds)
        vm.toggle(9)
        advanceUntilIdle()
        assertTrue(9 in vm.uiState.value.favoriteIds)
        vm.toggle(9)
        advanceUntilIdle()
        assertFalse(9 in vm.uiState.value.favoriteIds)

        repo.failNext = ApiException.Network()
        vm.toggle(1)
        advanceUntilIdle()
        assertTrue(1 in vm.uiState.value.favoriteIds)
        assertTrue(vm.uiState.value.error!!.startsWith("No se pudo conectar"))
    }
}
