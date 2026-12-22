package pe.edu.unap.explorepuno.feature.favorites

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
import pe.edu.unap.explorepuno.core.testing.FakeLocationProvider
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.GeoPoint
import pe.edu.unap.explorepuno.domain.model.LocationResult
import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.model.User

/** Favoritos y recomendaciones (I4, CA-05, RF-09, RF-12). */
@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = FakeCommunityRepository()
    private val signedIn = SessionState.SignedIn(User(2, "Turista", "turista@explorepuno.pe", Role.USUARIO, false))

    @Test
    fun `sin sesion hay recomendaciones pero no se piden favoritos`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = FavoritesViewModel(repo, FakeLocationProvider(), FakeAuthRepository(SessionState.Guest))
        advanceUntilIdle()
        val state = vm.uiState.value
        assertFalse(state.isSignedIn)
        assertTrue(state.favorites is UiState.Loading)
        assertEquals(2, state.visibleRecommendations.size)
        assertFalse("sin permiso no se ofrece ordenar por cercanía", state.canSortByDistance)
    }

    @Test
    fun `CA-05 los favoritos vienen del servidor y quitar uno actualiza la lista`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = FavoritesViewModel(repo, FakeLocationProvider(), FakeAuthRepository(signedIn))
        advanceUntilIdle()
        assertEquals(listOf(1, 2), (vm.uiState.value.favorites as UiState.Success).data.map { it.id })

        vm.remove(1)
        advanceUntilIdle()
        assertEquals(listOf(2), (vm.uiState.value.favorites as UiState.Success).data.map { it.id })
        vm.remove(2)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.favorites is UiState.Empty)
    }

    @Test
    fun `al volver a la pestana aparece lo guardado en la ficha y sin red la lista no se pierde`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = FavoritesViewModel(repo, FakeLocationProvider(), FakeAuthRepository(signedIn))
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
        assertEquals(2, vm.uiState.value.visibleRecommendations.size)
    }

    @Test
    fun `si quitar falla la lista queda igual y se explica`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = FavoritesViewModel(repo, FakeLocationProvider(), FakeAuthRepository(signedIn))
        advanceUntilIdle()
        repo.failNext = ApiException.Network()
        vm.remove(1)
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.actionError)
        assertEquals(2, (vm.uiState.value.favorites as UiState.Success).data.size)
    }

    @Test
    fun `con permiso la cercania se calcula en el telefono y se puede ordenar`() = runTest(mainDispatcherRule.dispatcher) {
        val plaza = GeoPoint(-15.8402, -70.0219)
        val location = FakeLocationProvider(permission = true, result = LocationResult.Found(plaza))
        val vm = FavoritesViewModel(repo, location, FakeAuthRepository(signedIn))
        advanceUntilIdle()
        assertTrue(vm.uiState.value.canSortByDistance)
        assertEquals(listOf(3, 4), vm.uiState.value.visibleRecommendations.map { it.recommendation.place.id })
        vm.toggleSortByDistance()
        assertEquals(listOf(4, 3), vm.uiState.value.visibleRecommendations.map { it.recommendation.place.id })
        assertTrue(vm.uiState.value.visibleRecommendations.all { it.distanceMeters != null })
        vm.toggleRules()
        assertTrue(vm.uiState.value.showRules)
        assertEquals(1, vm.uiState.value.rules.size)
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
