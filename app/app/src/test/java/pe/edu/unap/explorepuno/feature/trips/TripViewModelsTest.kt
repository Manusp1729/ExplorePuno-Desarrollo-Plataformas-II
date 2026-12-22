package pe.edu.unap.explorepuno.feature.trips

import androidx.lifecycle.SavedStateHandle
import java.time.LocalDate
import java.time.ZoneId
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
import pe.edu.unap.explorepuno.core.testing.FakeClock
import pe.edu.unap.explorepuno.core.testing.FakeTripRepository
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.model.User

/** Itinerarios (I3, RF-07, RF-08, CA-04): agenda, crear, reordenar, marcar y quitar. */
@OptIn(ExperimentalCoroutinesApi::class)
class TripViewModelsTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = FakeTripRepository()
    private val today = LocalDate.of(2027, 1, 10)
    private val clock = FakeClock(today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 3_600_000)
    private val signedIn = SessionState.SignedIn(User(2, "Turista", "turista@explorepuno.pe", Role.USUARIO, false))

    private fun detail(id: String = "1") = TripDetailViewModel(SavedStateHandle(mapOf(TripDetailViewModel.TRIP_ID_ARG to id)), repo, clock)

    private fun addToTrip(session: SessionState = signedIn) = AddToTripViewModel(repo, FakeAuthRepository(session), clock)

    private val TripDetailViewModel.shown get() = (uiState.value.trip as UiState.Success).data

    @Test
    fun `sin sesion la agenda no consulta el servidor`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = TripsViewModel(repo, FakeAuthRepository(SessionState.Guest), clock)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isSignedIn)
        assertTrue(vm.uiState.value.trips is UiState.Loading)
    }

    @Test
    fun `al volver a la agenda tras eliminar ya no aparece el itinerario borrado`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = TripsViewModel(repo, FakeAuthRepository(signedIn), clock)
        advanceUntilIdle()
        assertEquals(1, (vm.uiState.value.trips as UiState.Success).data.size)
        repo.delete(1)
        vm.refresh()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.trips is UiState.Empty)
    }

    @Test
    fun `crear valida en el cliente y luego abre el itinerario nuevo`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = TripsViewModel(repo, FakeAuthRepository(signedIn), clock)
        advanceUntilIdle()
        assertEquals(1, (vm.uiState.value.trips as UiState.Success).data.size)

        vm.openCreate()
        assertEquals(today, vm.uiState.value.form!!.date)
        vm.onNameChange("ab")
        var opened: Int? = null
        vm.create { opened = it }
        advanceUntilIdle()
        assertEquals("El nombre debe tener al menos 3 caracteres", vm.uiState.value.form!!.nameError)
        assertNull(opened)

        vm.onNameChange("Ruta al lago")
        vm.onDateChange(LocalDate.of(2027, 2, 1))
        vm.create { opened = it }
        advanceUntilIdle()
        assertEquals(2, opened)
        assertNull(vm.uiState.value.form)
        assertEquals(listOf("Fin de semana", "Ruta al lago"), (vm.uiState.value.trips as UiState.Success).data.map { it.name })
    }

    @Test
    fun `CA-04 subir una parada envia el orden completo y lo muestra`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = detail()
        advanceUntilIdle()

        vm.move(stopId = 3, offset = -1)
        advanceUntilIdle()

        assertEquals(listOf(listOf(1, 3, 2)), repo.reorders)
        val trip = (vm.uiState.value.trip as UiState.Success).data
        assertEquals(listOf(1 to 1, 3 to 2, 2 to 3), trip.stops.map { it.id to it.order })

        vm.move(stopId = 1, offset = -1) // ya es la primera: no hace nada
        advanceUntilIdle()
        assertEquals(1, repo.reorders.size)
    }

    @Test
    fun `marcar visitado y quitar una parada renumeran sin huecos`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = detail()
        advanceUntilIdle()
        vm.setVisited(2, true)
        advanceUntilIdle()
        vm.remove(1)
        advanceUntilIdle()
        val stops = (vm.uiState.value.trip as UiState.Success).data.stops
        assertEquals(listOf(2 to 1, 3 to 2), stops.map { it.id to it.order })
        assertTrue(stops.first().visited)
    }

    @Test
    fun `sin red el cambio falla con un mensaje y se conserva lo que se veia`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = detail()
        advanceUntilIdle()
        repo.failNext = ApiException.Network()
        vm.move(stopId = 2, offset = 1)
        advanceUntilIdle()
        val state = vm.uiState.value
        assertTrue(state.actionError!!.startsWith("No se pudo conectar"))
        assertEquals(listOf(1, 2, 3), (state.trip as UiState.Success).data.stops.map { it.id })
        assertFalse(state.isBusy)
    }

    @Test
    fun `un itinerario ajeno o inexistente muestra error y eliminar avisa para volver`() = runTest(mainDispatcherRule.dispatcher) {
        val ajeno = detail("99")
        advanceUntilIdle()
        assertEquals("Itinerario no encontrado", (ajeno.uiState.value.trip as UiState.Error).message)

        val vm = detail()
        advanceUntilIdle()
        vm.askDelete()
        vm.delete()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.deleted)
        assertTrue(repo.trips.isEmpty())
    }

    @Test
    fun `agregar desde la ficha avisa si el lugar ya estaba`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = addToTrip()
        vm.open()
        advanceUntilIdle()
        val trip = (vm.uiState.value.trips as UiState.Success).data.first()

        vm.add(trip, placeId = 999)
        advanceUntilIdle()
        assertEquals("Agregado a «Fin de semana».", vm.uiState.value.message)

        vm.open()
        advanceUntilIdle()
        vm.add(trip, placeId = 999)
        advanceUntilIdle()
        assertEquals("Ese lugar ya está en el itinerario", vm.uiState.value.error)
    }

    @Test
    fun `las notas del itinerario se crean, se editan y se pueden borrar`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = detail()
        advanceUntilIdle()
        vm.openEdit()
        vm.onNotesChange("x".repeat(501))
        vm.saveEdit()
        advanceUntilIdle()
        assertEquals("Las notas no pueden pasar de 500 caracteres", vm.uiState.value.form!!.notesError)

        vm.onNotesChange(" Salir a las 7 ")
        vm.saveEdit()
        advanceUntilIdle()
        assertNull(vm.uiState.value.form)
        assertEquals("Salir a las 7", vm.shown.notes)

        vm.openEdit()
        assertEquals("Salir a las 7", vm.uiState.value.form!!.notes)
        vm.onNotesChange("")
        vm.saveEdit()
        advanceUntilIdle()
        assertNull(vm.shown.notes)
    }

    @Test
    fun `la nota de una parada se guarda, y si falla la red no se pierde lo escrito`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = detail()
        advanceUntilIdle()
        vm.openNote(2)
        vm.onNoteChange("Llevar abrigo")
        repo.failNext = ApiException.Network()
        vm.saveNote()
        advanceUntilIdle()
        assertEquals("Llevar abrigo", vm.uiState.value.noteForm!!.text)
        assertTrue(vm.uiState.value.noteForm!!.error!!.startsWith("No se pudo conectar"))

        vm.saveNote()
        advanceUntilIdle()
        assertNull(vm.uiState.value.noteForm)
        assertEquals("Llevar abrigo", vm.shown.stops[1].note)

        vm.openNote(2)
        vm.onNoteChange("x".repeat(301))
        vm.saveNote()
        assertEquals("La nota no puede pasar de 300 caracteres", vm.uiState.value.noteForm!!.error)
    }

    @Test
    fun `deshacer devuelve la parada a su sitio con su nota y su marca`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = detail()
        advanceUntilIdle()
        repo.setNote(1, 2, "Comprar entradas")
        repo.setVisited(1, 2, true)
        vm.load()
        advanceUntilIdle()

        vm.remove(2)
        advanceUntilIdle()
        assertEquals(listOf(10, 30), vm.shown.stops.map { it.place.id })
        assertEquals(20, vm.uiState.value.removed!!.stop.place.id)

        vm.undoRemove()
        advanceUntilIdle()
        assertEquals(listOf(10, 20, 30), vm.shown.stops.map { it.place.id })
        assertEquals("Comprar entradas", vm.shown.stops[1].note)
        assertTrue(vm.shown.stops[1].visited)
        assertNull(vm.uiState.value.removed)
    }

    @Test
    fun `al volver del mapa el detalle muestra los lugares nuevos`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = detail()
        advanceUntilIdle()
        repo.addStop(1, 999)
        vm.refresh()
        advanceUntilIdle()
        assertEquals(listOf(10, 20, 30, 999), vm.shown.stops.map { it.place.id })
    }

    @Test
    fun `agregar sin sesion invita a entrar y no consulta el servidor`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = addToTrip(SessionState.Guest)
        vm.open()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isOpen)
        assertTrue(vm.uiState.value.needsLogin)
        assertTrue(vm.uiState.value.trips is UiState.Loading)
    }

    @Test
    fun `reintentar vuelve a pedir los itinerarios`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = addToTrip()
        repo.failNext = ApiException.Network()
        vm.open()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.trips is UiState.Error)
        vm.load()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.trips is UiState.Success)
    }

    @Test
    fun `desde un lugar se puede crear un itinerario nuevo que ya lo incluye`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = addToTrip()
        vm.open()
        advanceUntilIdle()
        vm.openCreate()
        vm.createAndAdd(placeId = 999)
        assertEquals("El nombre debe tener al menos 3 caracteres", vm.uiState.value.form!!.nameError)

        vm.onNameChange("Islas del lago")
        vm.createAndAdd(placeId = 999)
        advanceUntilIdle()
        assertEquals("Agregado a «Islas del lago».", vm.uiState.value.message)
        assertFalse(vm.uiState.value.isOpen)
        assertEquals(listOf(999), repo.trips.getValue(2).stops.map { it.place.id })
    }
}
