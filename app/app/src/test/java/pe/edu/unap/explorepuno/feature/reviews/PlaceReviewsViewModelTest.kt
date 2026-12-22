package pe.edu.unap.explorepuno.feature.reviews

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.core.testing.FakeAuthRepository
import pe.edu.unap.explorepuno.core.testing.FakeCommunityRepository
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.PlaceReviews
import pe.edu.unap.explorepuno.domain.model.ReportReason
import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.model.User

/** Reseñas en la ficha (I4, CA-06): validar, publicar, editar, borrar, reportar y el aviso de repetida. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlaceReviewsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = FakeCommunityRepository()
    private val signedIn = SessionState.SignedIn(User(3, "Turista Dos", "turista2@explorepuno.pe", Role.USUARIO, false))

    private fun viewModel(session: SessionState = signedIn) =
        PlaceReviewsViewModel(SavedStateHandle(mapOf(PlaceReviewsViewModel.PLACE_ID_ARG to "7")), repo, FakeAuthRepository(session))

    private val PlaceReviewsUiState.data: PlaceReviews get() = (reviews as UiState.Success).data

    @Test
    fun `carga las resenas con el promedio y sin sesion no hay formulario propio`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = viewModel(SessionState.Guest)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isSignedIn)
        assertEquals(4.5, vm.uiState.value.data.average!!, 0.001)
        assertEquals(2, vm.uiState.value.data.count)
        assertNull(vm.uiState.value.data.mine)
    }

    @Test
    fun `CA-06 una resena invalida no se envia y una valida actualiza el promedio`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.openForm()
        vm.onComment("ok")
        vm.submit()
        advanceUntilIdle()
        val form = vm.uiState.value.form!!
        assertEquals("Elige de 1 a 5 estrellas", form.ratingError)
        assertEquals("El comentario debe tener al menos 5 caracteres", form.commentError)
        assertTrue(repo.created.isEmpty())

        vm.onRating(3)
        vm.onComment("  Bonito y tranquilo  ")
        vm.submit()
        advanceUntilIdle()
        assertEquals(listOf(Triple(7, 3, "  Bonito y tranquilo  ")), repo.created)
        val state = vm.uiState.value
        assertNull(state.form)
        assertEquals("Gracias, tu reseña ya se publicó.", state.message)
        assertEquals(4.0, state.data.average!!, 0.001)
        assertEquals("Bonito y tranquilo", state.data.mine!!.comment)
    }

    @Test
    fun `editar abre el formulario con la resena propia y borrar la quita`() = runTest(mainDispatcherRule.dispatcher) {
        repo.placeReviews.add(pe.edu.unap.explorepuno.core.testing.review(50, 2, own = true))
        val vm = viewModel()
        advanceUntilIdle()
        vm.openForm()
        assertEquals(50, vm.uiState.value.form!!.editingId)
        assertEquals(2, vm.uiState.value.form!!.rating)
        vm.onRating(5)
        vm.submit()
        advanceUntilIdle()
        assertEquals(5, vm.uiState.value.data.mine!!.rating)

        vm.askDelete()
        assertTrue(vm.uiState.value.confirmDelete)
        vm.delete()
        advanceUntilIdle()
        assertNull(vm.uiState.value.data.mine)
        assertEquals("Tu reseña se borró.", vm.uiState.value.message)
    }

    @Test
    fun `una resena repetida muestra el mensaje del servidor y recarga`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.openForm()
        vm.onRating(4)
        vm.onComment("Me gustó bastante")
        // Otra pestaña ya la había publicado.
        repo.placeReviews.add(pe.edu.unap.explorepuno.core.testing.review(60, 1, own = true))
        vm.submit()
        advanceUntilIdle()
        assertEquals("Ya calificaste este lugar. Puedes editar tu reseña.", vm.uiState.value.form!!.error)
        assertEquals(60, vm.uiState.value.data.mine!!.id)
    }

    @Test
    fun `reportar pide el motivo, se envia una vez y la resena queda marcada`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.openReport(2)
        vm.submitReport()
        assertEquals("Elige un motivo", vm.uiState.value.report!!.reasonError)
        vm.onReportReason(ReportReason.OTHER)
        vm.submitReport()
        assertEquals("Explica el motivo (al menos 5 caracteres)", vm.uiState.value.report!!.detailError)
        assertTrue(repo.reports.isEmpty())

        vm.onReportDetail("Habla de otra isla")
        vm.submitReport()
        advanceUntilIdle()
        assertEquals(listOf(Triple(2, ReportReason.OTHER, "Habla de otra isla")), repo.reports)
        val state = vm.uiState.value
        assertNull(state.report)
        assertEquals("Gracias. El administrador revisará la reseña.", state.message)
        assertEquals(listOf(2), state.data.reviews.filter { it.isReported }.map { it.id })
        assertEquals(2, state.data.count)

        vm.openReport(2)
        assertNull("una ya reportada no se vuelve a abrir", vm.uiState.value.report)
    }

    @Test
    fun `un reporte repetido se marca y sin red el formulario sigue abierto`() = runTest(mainDispatcherRule.dispatcher) {
        repo.reports += Triple(1, ReportReason.SPAM, "")
        val vm = viewModel()
        advanceUntilIdle()
        vm.openReport(1)
        vm.onReportReason(ReportReason.SPAM)
        repo.failNext = ApiException.Network()
        vm.submitReport()
        advanceUntilIdle()
        val report = vm.uiState.value.report!!
        assertTrue(report.error!!.startsWith("No se pudo conectar"))
        assertEquals(ReportReason.SPAM, report.reason)
        assertFalse(report.isSending)

        vm.submitReport()
        advanceUntilIdle()
        assertNull(vm.uiState.value.report)
        assertEquals("Ya reportaste esta reseña. El administrador la revisará.", vm.uiState.value.message)
        assertTrue(vm.uiState.value.data.reviews.first { it.id == 1 }.isReported)
    }

    @Test
    fun `no se reporta sin sesion ni la resena propia`() = runTest(mainDispatcherRule.dispatcher) {
        repo.placeReviews.add(pe.edu.unap.explorepuno.core.testing.review(50, 2, own = true))
        val guest = viewModel(SessionState.Guest)
        val mine = viewModel()
        advanceUntilIdle()
        guest.openReport(1)
        mine.openReport(50)
        assertNull(guest.uiState.value.report)
        assertNull(mine.uiState.value.report)
    }

    @Test
    fun `sin red las resenas muestran un error recuperable`() = runTest(mainDispatcherRule.dispatcher) {
        repo.failNext = ApiException.Network()
        val vm = viewModel()
        advanceUntilIdle()
        assertTrue((vm.uiState.value.reviews as UiState.Error).message.startsWith("No se pudo conectar"))
        vm.load()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.reviews is UiState.Success)
    }
}
