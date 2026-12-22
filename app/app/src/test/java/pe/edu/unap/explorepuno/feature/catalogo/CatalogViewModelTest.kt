package pe.edu.unap.explorepuno.feature.catalogo

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.core.testing.FakeCatalogRepository
import pe.edu.unap.explorepuno.core.testing.FakeCategoryRepository
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.core.testing.catalogPlace
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.PlaceType

/** Explorar (CA-01, CA-02, RF-15): búsqueda, filtros, "Cargar más" y estados de error y vacío. */
@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val catalog = FakeCatalogRepository()

    private fun viewModel() = CatalogViewModel(catalog, FakeCategoryRepository())

    @Test
    fun `al abrir muestra la primera pagina y permite cargar mas sin repetir lugares`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val first = vm.uiState.value
        assertEquals(20, (first.results as UiState.Success).data.size)
        assertEquals(25, first.total)
        assertTrue(first.hasMore)

        vm.loadMore()
        advanceUntilIdle()
        val second = vm.uiState.value
        val ids = (second.results as UiState.Success).data.map { it.id }
        assertEquals((1..25).toList(), ids)
        assertFalse(second.hasMore)
        assertEquals(2, catalog.searches.last().second)
    }

    @Test
    fun `la busqueda espera a que se deje de escribir y sin resultados muestra vacio`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val before = catalog.searches.size

        vm.onQueryChange("z")
        vm.onQueryChange("zz")
        vm.onQueryChange("zzzz-no-existe")
        advanceTimeBy(CatalogViewModel.SEARCH_DEBOUNCE_MILLIS - 1)
        assertEquals(before, catalog.searches.size)
        advanceUntilIdle()

        assertEquals(before + 1, catalog.searches.size)
        assertEquals("zzzz-no-existe", catalog.searches.last().first.query)
        val empty = vm.uiState.value.results as UiState.Empty
        assertEquals("Sin resultados", empty.title)
    }

    @Test
    fun `el filtro de tipo se envia y quita una categoria de otro tipo`() = runTest(mainDispatcherRule.dispatcher) {
        catalog.places = listOf(catalogPlace(1), catalogPlace(2, PlaceType.NEGOCIO))
        val vm = viewModel()
        advanceUntilIdle()

        vm.onCategorySelected("arqueologia")
        advanceUntilIdle()
        vm.onTypeSelected(PlaceType.NEGOCIO)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(PlaceType.NEGOCIO, catalog.searches.last().first.type)
        assertNull(state.filter.categorySlug)
        assertEquals(listOf("restaurantes"), state.visibleCategories.map { it.slug })
        assertEquals(listOf(2), (state.results as UiState.Success).data.map { it.id })
    }

    @Test
    fun `sin red muestra el error en espanol y reintentar vuelve a cargar`() = runTest(mainDispatcherRule.dispatcher) {
        catalog.failNext = ApiException.Network()
        val vm = viewModel()
        advanceUntilIdle()
        val error = vm.uiState.value.results as UiState.Error
        assertTrue(error.message.startsWith("No se pudo conectar con el servidor"))

        vm.retry()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.results is UiState.Success)
    }

    @Test
    fun `si falla cargar mas se conserva lo que ya se veia`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        catalog.failNext = ApiException.Network()

        vm.loadMore()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(20, (state.results as UiState.Success).data.size)
        assertTrue(state.loadMoreError!!.startsWith("No se pudo conectar"))
        assertTrue(state.hasMore)
    }
}
