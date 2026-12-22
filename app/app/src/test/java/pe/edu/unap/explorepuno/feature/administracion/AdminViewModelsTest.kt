package pe.edu.unap.explorepuno.feature.administracion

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
import pe.edu.unap.explorepuno.core.testing.FakeAdminRepository
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.PlaceStatus
import pe.edu.unap.explorepuno.domain.model.PlaceType
import pe.edu.unap.explorepuno.domain.model.ReviewFilter
import pe.edu.unap.explorepuno.domain.model.Role

/** Panel de administración (RF-14, CA-08): cada pestaña llama a la ruta correcta y muestra lo que pasó. */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModelsTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = FakeAdminRepository()

    private fun <T> UiState<List<T>>.list(): List<T> = (this as UiState.Success).data

    @Test
    fun `cambiar el rol de un usuario lo guarda y relee la lista`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = AdminUsersViewModel(repo)
        advanceUntilIdle()
        val turista = vm.items.value.list().first { it.id == 2 }

        vm.openRole(turista)
        vm.changeRole(Role.RESPONSABLE)
        advanceUntilIdle()

        assertEquals(Role.RESPONSABLE, vm.items.value.list().first { it.id == 2 }.role)
        assertNull(vm.roleFor.value)
        assertTrue(vm.message.value!!.contains("responsable de negocio"))
    }

    @Test
    fun `elegir el mismo rol no llama al servidor`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = AdminUsersViewModel(repo)
        advanceUntilIdle()
        vm.openRole(vm.items.value.list().first { it.id == 2 })
        vm.changeRole(Role.USUARIO)
        advanceUntilIdle()
        assertTrue(repo.calls.isEmpty())
    }

    @Test
    fun `el 409 del servidor al desactivarse a si mismo se muestra como mensaje`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = AdminUsersViewModel(repo)
        advanceUntilIdle()
        repo.failNext = ApiException.Http(409, "OPERACION_NO_PERMITIDA", "No puedes desactivar tu propia cuenta")

        vm.toggleActive(vm.items.value.list().first { it.id == 1 })
        advanceUntilIdle()

        assertEquals("No puedes desactivar tu propia cuenta", vm.message.value)
        assertTrue(vm.items.value.list().first { it.id == 1 }.isActive)
        assertNull(vm.busyId.value)
    }

    @Test
    fun `la clave temporal pide confirmacion y se muestra una vez`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = AdminUsersViewModel(repo)
        advanceUntilIdle()
        val turista = vm.items.value.list().first { it.id == 2 }

        vm.askTemporaryPassword(turista)
        assertTrue(repo.calls.isEmpty())
        vm.generateTemporaryPassword()
        advanceUntilIdle()

        assertEquals(turista to "Tmp-1234-abcd", vm.temporaryPassword.value)
        vm.dismissTemporaryPassword()
        assertNull(vm.temporaryPassword.value)
    }

    @Test
    fun `buscar filtra por nombre o correo y sin resultados muestra vacio`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = AdminUsersViewModel(repo)
        advanceUntilIdle()
        vm.onQueryChange("turista")
        vm.load()
        advanceUntilIdle()
        assertEquals(listOf(2), vm.items.value.list().map { it.id })

        vm.onQueryChange("nadie")
        vm.load()
        advanceUntilIdle()
        assertTrue(vm.items.value is UiState.Empty)
    }

    @Test
    fun `ocultar una resena exige motivo de al menos 5 caracteres`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = AdminReviewsViewModel(repo)
        advanceUntilIdle()
        vm.askHide(vm.items.value.list().first { it.id == 10 })

        vm.onReasonChange("mal")
        vm.confirmHide()
        assertNotNull(vm.dialog.value!!.error)
        assertTrue(repo.calls.isEmpty())

        vm.onReasonChange("Lenguaje ofensivo")
        vm.confirmHide()
        advanceUntilIdle()

        assertNull(vm.dialog.value)
        assertEquals(listOf("resena 10 ocultar=true motivo=Lenguaje ofensivo"), repo.calls)
        assertTrue(vm.items.value.list().first { it.id == 10 }.isHidden)
    }

    @Test
    fun `volver a mostrar y filtrar resenas`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = AdminReviewsViewModel(repo)
        advanceUntilIdle()
        vm.setFilter(ReviewFilter.HIDDEN)
        advanceUntilIdle()
        assertEquals(ReviewFilter.HIDDEN, repo.lastReviewFilter)
        val oculta = vm.items.value.list().single()

        vm.show(oculta)
        advanceUntilIdle()

        assertEquals("resena 11 ocultar=false motivo=null", repo.calls.single())
        assertTrue("ya no queda ninguna oculta", vm.items.value is UiState.Empty)
    }

    @Test
    fun `aprobar una solicitud la saca de pendientes`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = AdminRequestsViewModel(repo)
        advanceUntilIdle()
        vm.approve(vm.items.value.list().single())
        advanceUntilIdle()
        assertEquals("solicitud 20 aprobar=true motivo=null", repo.calls.single())
        assertEquals("Sin solicitudes pendientes", (vm.items.value as UiState.Empty).title)
    }

    @Test
    fun `al volver a la pestana aparece la solicitud que llego mientras tanto`() = runTest(mainDispatcherRule.dispatcher) {
        repo.requests.clear()
        val vm = AdminRequestsViewModel(repo)
        advanceUntilIdle()
        assertTrue(vm.items.value is UiState.Empty)

        repo.requests += FakeAdminRepository().requests
        vm.refresh()
        advanceUntilIdle()

        assertEquals(listOf(20), vm.items.value.list().map { it.id })
    }

    @Test
    fun `rechazar una solicitud sin motivo no se envia`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = AdminRequestsViewModel(repo)
        advanceUntilIdle()
        vm.askReject(vm.items.value.list().single())
        vm.confirmReject()
        assertNotNull(vm.dialog.value!!.error)

        vm.onReasonChange("Horario incorrecto")
        vm.confirmReject()
        advanceUntilIdle()
        assertEquals("solicitud 20 aprobar=false motivo=Horario incorrecto", repo.calls.single())
    }

    @Test
    fun `publicar un borrador y ocultar un lugar publicado`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = AdminCatalogViewModel(repo)
        advanceUntilIdle()
        val (publicado, borrador) = vm.items.value.list()

        vm.togglePublished(borrador)
        advanceUntilIdle()
        vm.togglePublished(publicado)
        advanceUntilIdle()

        assertEquals(listOf("lugar 31 PUBLICADO", "lugar 30 OCULTO"), repo.calls)
        assertEquals(listOf(PlaceStatus.OCULTO, PlaceStatus.PUBLICADO), vm.items.value.list().map { it.status })
    }

    @Test
    fun `crear categoria valida el nombre y luego recarga la lista`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = AdminCatalogViewModel(repo)
        advanceUntilIdle()
        vm.openForm()
        vm.onNameChange("x")
        vm.createCategory()
        assertNotNull(vm.form.value!!.error)

        vm.onNameChange("Festividades")
        vm.onTypeChange(PlaceType.ATRACTIVO)
        vm.createCategory()
        advanceUntilIdle()

        assertNull(vm.form.value)
        assertEquals(2, (vm.categories.value as UiState.Success).data.size)
    }

    @Test
    fun `una categoria repetida deja el error en el formulario`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = AdminCatalogViewModel(repo)
        advanceUntilIdle()
        vm.openForm()
        vm.onNameChange("Arqueología")
        repo.failNext = ApiException.Http(409, "CATEGORIA_REPETIDA", "Ya existe una categoría con ese nombre")
        vm.createCategory()
        advanceUntilIdle()
        assertEquals("Ya existe una categoría con ese nombre", vm.form.value!!.error)
    }

    @Test
    fun `sin red la pestana muestra error y no se cierra`() = runTest(mainDispatcherRule.dispatcher) {
        repo.failNext = ApiException.Network()
        val vm = AdminUsersViewModel(repo)
        advanceUntilIdle()
        assertTrue((vm.items.value as UiState.Error).message.contains("No se pudo conectar"))
        vm.load()
        advanceUntilIdle()
        assertEquals(2, vm.items.value.list().size)
    }

}
