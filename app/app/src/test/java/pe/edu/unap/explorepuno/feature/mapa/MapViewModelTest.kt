package pe.edu.unap.explorepuno.feature.mapa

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
import pe.edu.unap.explorepuno.core.testing.FakeCatalogRepository
import pe.edu.unap.explorepuno.core.testing.FakeLocationProvider
import pe.edu.unap.explorepuno.core.testing.FakeTripRepository
import pe.edu.unap.explorepuno.core.testing.tripStop
import pe.edu.unap.explorepuno.domain.model.Trip
import java.time.LocalDate
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.core.testing.catalogPlace
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.Geo
import pe.edu.unap.explorepuno.domain.model.GeoPoint
import pe.edu.unap.explorepuno.domain.model.LocationResult
import pe.edu.unap.explorepuno.domain.model.PlaceType

/** Mapa (I3, CA-03, RF-05, RF-06): permiso concedido, denegado, sin señal y distancias. */
@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val uros = catalogPlace(1, name = "Uros").copy(latitude = -15.8189, longitude = -69.9689)
    private val sillustani = catalogPlace(2, name = "Sillustani").copy(latitude = -15.7208, longitude = -70.1578)
    private val hostal = catalogPlace(3, PlaceType.NEGOCIO, "Hostal").copy(latitude = -15.84, longitude = -70.025)
    private val sinCoordenadas = catalogPlace(4, name = "Sin punto").copy(latitude = null, longitude = null)
    private val catalog = FakeCatalogRepository(listOf(uros, sillustani, hostal, sinCoordenadas))

    @Test
    fun `sin permiso el mapa carga igual y no pide la ubicacion`() = runTest(mainDispatcherRule.dispatcher) {
        val location = FakeLocationProvider(permission = false)
        val vm = MapViewModel(catalog, location, FakeTripRepository(), SavedStateHandle())
        advanceUntilIdle()
        val state = vm.uiState.value
        assertEquals(LocationStatus.NOT_REQUESTED, state.locationStatus)
        assertEquals(0, location.calls)
        assertEquals(listOf("Hostal", "Sillustani", "Uros"), state.visiblePlaces.map { it.place.name })
        assertTrue(state.visiblePlaces.all { it.distanceMeters == null })
    }

    @Test
    fun `CA-03 permiso denegado se explica y el mapa sigue funcionando`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = MapViewModel(catalog, FakeLocationProvider(), FakeTripRepository(), SavedStateHandle())
        advanceUntilIdle()
        vm.onPermissionResult(granted = false)
        assertEquals(LocationStatus.PERMISSION_DENIED, vm.uiState.value.locationStatus)
        assertTrue(vm.uiState.value.places is UiState.Success)
    }

    @Test
    fun `CA-03 permiso concedido ordena por distancia desde la posicion`() = runTest(mainDispatcherRule.dispatcher) {
        val plaza = GeoPoint(-15.8402, -70.0219)
        val location = FakeLocationProvider(permission = true, result = LocationResult.Found(plaza))
        val vm = MapViewModel(catalog, location, FakeTripRepository(), SavedStateHandle())
        advanceUntilIdle()
        val state = vm.uiState.value
        assertEquals(LocationStatus.FOUND, state.locationStatus)
        assertEquals(plaza, state.userLocation)
        assertEquals(listOf("Hostal", "Uros", "Sillustani"), state.visiblePlaces.map { it.place.name })
        val aSillustani = state.visiblePlaces.last().distanceMeters!!
        assertTrue("Sillustani está a unos 20 km de la plaza", aSillustani in 17_000.0..23_000.0)
    }

    @Test
    fun `sin senal o con la ubicacion apagada se avisa con un estado propio`() = runTest(mainDispatcherRule.dispatcher) {
        val location = FakeLocationProvider(permission = true, result = LocationResult.NoSignal)
        val vm = MapViewModel(catalog, location, FakeTripRepository(), SavedStateHandle())
        advanceUntilIdle()
        assertEquals(LocationStatus.NO_SIGNAL, vm.uiState.value.locationStatus)
        location.result = LocationResult.Disabled
        vm.locate()
        advanceUntilIdle()
        assertEquals(LocationStatus.DISABLED, vm.uiState.value.locationStatus)
    }

    @Test
    fun `filtrar y seleccionar un punto, y error de red recuperable`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = MapViewModel(catalog, FakeLocationProvider(), FakeTripRepository(), SavedStateHandle())
        advanceUntilIdle()
        vm.select(1)
        assertEquals("Uros", vm.uiState.value.selected?.place?.name)
        vm.onTypeSelected(PlaceType.NEGOCIO)
        assertEquals(listOf("Hostal"), vm.uiState.value.visiblePlaces.map { it.place.name })
        assertNull(vm.uiState.value.selectedId)

        catalog.failNext = ApiException.Network()
        vm.load()
        advanceUntilIdle()
        assertTrue((vm.uiState.value.places as UiState.Error).message.startsWith("No se pudo conectar"))
        vm.load()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.places is UiState.Success)
    }

    @Test
    fun `desde la ficha el mapa abre con ese lugar seleccionado, aunque haya ubicacion`() = runTest(mainDispatcherRule.dispatcher) {
        val location = FakeLocationProvider(permission = true, result = LocationResult.Found(GeoPoint(-15.84, -70.02)))
        val vm = MapViewModel(catalog, location, FakeTripRepository(), SavedStateHandle(mapOf(MapViewModel.FOCUS_ARG to 2)))
        advanceUntilIdle()
        val state = vm.uiState.value
        assertEquals(2, state.focusId)
        assertEquals("Sillustani", state.focused?.place?.name)
        assertEquals("Sillustani", state.selected?.place?.name)
        assertEquals(-15.7208, state.focused!!.point.latitude, 0.0001)
        assertEquals(LocationStatus.FOUND, state.locationStatus)
        assertFalse(state.focusNotFound)
    }

    @Test
    fun `la pestana Mapa no trae lugar y un lugar sin coordenadas se avisa`() = runTest(mainDispatcherRule.dispatcher) {
        val tab = MapViewModel(catalog, FakeLocationProvider(), FakeTripRepository(), SavedStateHandle())
        advanceUntilIdle()
        assertNull(tab.uiState.value.focusId)
        assertNull(tab.uiState.value.selectedId)
        assertFalse(tab.uiState.value.focusNotFound)

        val sinPunto = MapViewModel(catalog, FakeLocationProvider(), FakeTripRepository(), SavedStateHandle(mapOf(MapViewModel.FOCUS_ARG to 4)))
        advanceUntilIdle()
        assertNull(sinPunto.uiState.value.focused)
        assertTrue(sinPunto.uiState.value.focusNotFound)
    }

    @Test
    fun `el recorrido de un itinerario muestra solo sus paradas, numeradas y en orden`() = runTest(mainDispatcherRule.dispatcher) {
        val repo = FakeTripRepository()
        // Paradas en orden 3 → 1 → 2 (ids de lugar 30, 10, 20); la 20 no tiene coordenadas.
        val stops = listOf(tripStop(3, 1, 30), tripStop(1, 2, 10), tripStop(2, 3, 20).let { it.copy(place = it.place.copy(latitude = null, longitude = null)) })
        repo.trips[1] = Trip(1, "Día en el lago", LocalDate.of(2027, 1, 16), null, 3, stops)
        val vm = MapViewModel(catalog, FakeLocationProvider(), repo, SavedStateHandle(mapOf(MapViewModel.TRIP_ARG to 1)))
        advanceUntilIdle()
        val state = vm.uiState.value
        assertEquals("Día en el lago", state.tripName)
        assertTrue(state.isTripRoute)
        assertEquals(listOf(30 to 1, 10 to 2), state.visiblePlaces.map { it.place.id to it.order })

        // Un itinerario ajeno o borrado (404) se explica con un error, no con un mapa vacío.
        val ajeno = MapViewModel(catalog, FakeLocationProvider(), repo, SavedStateHandle(mapOf(MapViewModel.TRIP_ARG to 99)))
        advanceUntilIdle()
        assertTrue(ajeno.uiState.value.places is UiState.Error)
    }

    @Test
    fun `formato de distancia con la convencion peruana`() {
        assertEquals("850 m", Geo.formatDistance(850.4))
        assertEquals("12.4 km", Geo.formatDistance(12_400.0))
        assertEquals(0.0, Geo.distanceMeters(GeoPoint(-15.0, -70.0), GeoPoint(-15.0, -70.0)), 0.001)
    }
}
