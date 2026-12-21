package pe.edu.unap.explorepuno.feature.business

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.core.testing.FakeCatalogRepository
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.core.testing.placeDetail
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.Business
import pe.edu.unap.explorepuno.domain.model.ChangeRequestDraft

/** Mis negocios (RF-13): solo viaja lo que cambió y los errores del servidor llegan al campo. */
@OptIn(ExperimentalCoroutinesApi::class)
class MyBusinessesViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val catalog = FakeCatalogRepository().apply {
        businesses = listOf(Business(placeDetail(11), "PUBLICADO", emptyList()))
    }

    @Test
    fun `sin negocios asignados muestra un estado vacio`() = runTest(mainDispatcherRule.dispatcher) {
        catalog.businesses = emptyList()
        val vm = MyBusinessesViewModel(catalog)
        advanceUntilIdle()
        assertEquals("Sin negocios asignados", (vm.uiState.value.businesses as UiState.Empty).title)
    }

    @Test
    fun `enviar solo manda el campo cambiado y cierra el formulario`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = MyBusinessesViewModel(catalog)
        advanceUntilIdle()
        val business = (vm.uiState.value.businesses as UiState.Success).data.first()

        vm.openForm(business)
        vm.onPhoneChange("951 222 333")
        vm.send()
        advanceUntilIdle()

        assertEquals(listOf(11 to ChangeRequestDraft(phone = "951 222 333")), catalog.sentDrafts)
        assertNull(vm.uiState.value.form)
        assertTrue(vm.uiState.value.message!!.startsWith("Solicitud enviada"))
    }

    @Test
    fun `sin cambios no se envia nada`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = MyBusinessesViewModel(catalog)
        advanceUntilIdle()
        vm.openForm((vm.uiState.value.businesses as UiState.Success).data.first())

        vm.send()
        advanceUntilIdle()

        assertTrue(catalog.sentDrafts.isEmpty())
        assertEquals("No cambiaste ningún dato.", vm.uiState.value.form?.error)
    }

    @Test
    fun `un 409 o un error de campo del servidor se muestran sin cerrar el formulario`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = MyBusinessesViewModel(catalog)
        advanceUntilIdle()
        vm.openForm((vm.uiState.value.businesses as UiState.Success).data.first())
        vm.onPhoneChange("abc")
        catalog.sendError = ApiException.Http(
            status = 400,
            codigo = "DATOS_INVALIDOS",
            message = "Revisa los datos",
            fieldErrors = mapOf("telefono" to "El teléfono solo puede tener números"),
        )

        vm.send()
        advanceUntilIdle()

        val form = vm.uiState.value.form
        assertNotNull(form)
        assertEquals("El teléfono solo puede tener números", form!!.fieldErrors["telefono"])
        assertEquals("Revisa los datos", form.error)

        vm.onPhoneChange("951 222 333")
        assertNull(vm.uiState.value.form!!.fieldErrors["telefono"])
    }
}
