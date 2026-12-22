package pe.edu.unap.explorepuno.feature.itinerarios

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
import pe.edu.unap.explorepuno.core.testing.tripStop
import pe.edu.unap.explorepuno.domain.model.summary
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

    private fun detail(id: Int = 1) = TripDetailViewModel(SavedStateHandle(mapOf(TripDetailViewModel.TRIP_ID_ARG to id)), repo, clock)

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
        vm.onNotesChange("x".repeat(501))
        vm.create { opened = it }
        advanceUntilIdle()
        assertEquals("Las notas no pueden pasar de 500 caracteres", vm.uiState.value.form!!.notesError)
        assertNull(opened)
        vm.onNotesChange("  Llevar abrigo  ")
        vm.create { opened = it }
        advanceUntilIdle()
        assertEquals(2, opened)
        assertEquals("Llevar abrigo", repo.trips[2]!!.notes)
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
        val ajeno = detail(99)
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
        val vm = AddToTripViewModel(repo)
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
    fun `editar cambia las notas y dejarlas en blanco las borra`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = detail()
        advanceUntilIdle()
        vm.openEdit()
        assertEquals("", vm.uiState.value.form!!.notes)
        vm.onNotesChange("Salir temprano al muelle")
        vm.saveEdit()
        advanceUntilIdle()
        assertEquals("Salir temprano al muelle", (vm.uiState.value.trip as UiState.Success).data.notes)

        vm.openEdit()
        assertEquals("Salir temprano al muelle", vm.uiState.value.form!!.notes)
        vm.onNotesChange("   ")
        vm.saveEdit()
        advanceUntilIdle()
        assertNull((vm.uiState.value.trip as UiState.Success).data.notes)
    }

    @Test
    fun `el resumen usa solo datos reales, distritos, visitadas y tramos en linea recta`() {
        val uros = tripStop(1, 1, 10).let { it.copy(visited = true, place = it.place.copy(latitude = -15.8189, longitude = -69.9689, district = "Puno")) }
        val catedral = tripStop(2, 2, 20).let { it.copy(place = it.place.copy(latitude = -15.8403, longitude = -70.0283, district = "Puno")) }
        val taquile = tripStop(3, 3, 30).let { it.copy(place = it.place.copy(latitude = -15.77, longitude = -69.685, district = "Amantaní")) }
        val trip = pe.edu.unap.explorepuno.domain.model.Trip(9, "Ruta", LocalDate.of(2027, 1, 1), null, 3, listOf(uros, catedral, taquile))
        val summary = trip.summary()
        assertEquals(listOf("Puno", "Amantaní"), summary.districts)
        assertEquals(1, summary.visitedCount)
        assertEquals(2, summary.legsMeters.size)
        // Uros → Catedral ≈ 6.7 km en línea recta (haversine con las coordenadas del catálogo).
        assertEquals(6700.0, summary.legsMeters[0]!!, 300.0)
        assertEquals(summary.legsMeters[0]!! + summary.legsMeters[1]!!, summary.straightLineMeters!!, 0.01)

        // Si a una parada le faltan coordenadas no se inventa un total.
        val sinPunto = trip.copy(stops = listOf(uros, catedral.copy(place = catedral.place.copy(latitude = null))))
        assertNull(sinPunto.summary().legsMeters.single())
        assertNull(sinPunto.summary().straightLineMeters)
    }
}
