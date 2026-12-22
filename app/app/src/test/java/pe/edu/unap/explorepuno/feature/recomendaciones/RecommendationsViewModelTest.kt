package pe.edu.unap.explorepuno.feature.recomendaciones

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.core.testing.FakeCommunityRepository
import pe.edu.unap.explorepuno.core.testing.FakeLocationProvider
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.domain.model.GeoPoint
import pe.edu.unap.explorepuno.domain.model.LocationResult

/** Recomendaciones con reglas transparentes (I4, módulo 7, RF-12). */
@OptIn(ExperimentalCoroutinesApi::class)
class RecommendationsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = FakeCommunityRepository()

    @Test
    fun `sin permiso hay recomendaciones pero no se ofrece ordenar por cercania`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = RecommendationsViewModel(repo, FakeLocationProvider())
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.visibleRecommendations.size)
        assertFalse(vm.uiState.value.canSortByDistance)
    }

    @Test
    fun `al actualizar sin red las recomendaciones no se pierden`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = RecommendationsViewModel(repo, FakeLocationProvider())
        advanceUntilIdle()
        repo.failNext = ApiException.Network()
        vm.refresh()
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.visibleRecommendations.size)
    }

    @Test
    fun `con permiso la cercania se calcula en el telefono y se puede ordenar`() = runTest(mainDispatcherRule.dispatcher) {
        val plaza = GeoPoint(-15.8402, -70.0219)
        val location = FakeLocationProvider(permission = true, result = LocationResult.Found(plaza))
        val vm = RecommendationsViewModel(repo, location)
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
}
