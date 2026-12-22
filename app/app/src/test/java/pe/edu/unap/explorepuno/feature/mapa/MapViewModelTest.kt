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
import pe.edu.unap.explorepuno.core.testing.MainDispatcherRule
import pe.edu.unap.explorepuno.core.testing.catalogPlace
import pe.edu.unap.explorepuno.core.ui.UiState
import pe.edu.unap.explorepuno.domain.model.Geo
import pe.edu.unap.explorepuno.domain.model.GeoPoint
import pe.edu.unap.explorepuno.domain.model.LocationResult
import pe.edu.unap.explorepuno.domain.model.PlaceType
import pe.edu.unap.explorepuno.domain.model.Trip
import java.time.LocalDate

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

    private fun mapViewModel(location: FakeLocationProvider, savedState: SavedStateHandle = SavedStateHandle()) =
        MapViewModel(catalog, location, FakeTripRepository(), savedState)

    @Test
    fun `sin permiso el mapa carga igual y no pide la ubicacion`() = runTest(mainDispatcherRule.dispatcher) {
        val location = FakeLocationProvider(permission = false)
        val vm = mapViewModel(location)
        advanceUntilIdle()
        val state = vm.uiState.value
        assertEquals(LocationStatus.NOT_REQUESTED, state.locationStatus)
        assertEquals(0, location.calls)
        assertEquals(listOf("Hostal", "Sillustani", "Uros"), state.visiblePlaces.map { it.place.name })
        assertTrue(state.visiblePlaces.all { it.distanceMeters == null })
    }

    @Test
    fun `CA-03 permiso denegado se explica y el mapa sigue funcionando`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = mapViewModel(FakeLocationProvider())
        advanceUntilIdle()
        vm.onPermissionResult(granted = false)
        assertEquals(LocationStatus.PERMISSION_DENIED, vm.uiState.value.locationStatus)
        assertTrue(vm.uiState.value.places is UiState.Success)
    }

    @Test
    fun `CA-03 permiso concedido ordena por distancia desde la posicion`() = runTest(mainDispatcherRule.dispatcher) {
        val plaza = GeoPoint(-15.8402, -70.0219)
        val location = FakeLocationProvider(permission = true, result = LocationResult.Found(plaza))
        val vm = mapViewModel(location)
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
        val vm = mapViewModel(location)
        advanceUntilIdle()
        assertEquals(LocationStatus.NO_SIGNAL, vm.uiState.value.locationStatus)
        location.result = LocationResult.Disabled
        vm.locate()
        advanceUntilIdle()
        assertEquals(LocationStatus.DISABLED, vm.uiState.value.locationStatus)
    }

    @Test
    fun `filtrar y seleccionar un punto, y error de red recuperable`() = runTest(mainDispatcherRule.dispatcher) {
        val vm = mapViewModel(FakeLocationProvider())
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
        // El mapa abre en Sillustani y no salta a la posición de la persona.
        assertEquals(MapCamera(GeoPoint(-15.7208, -70.1578), 16.0), vm.camera)
        assertNull(state.moveTo)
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
    fun `formato de distancia con la convencion peruana`() {
        assertEquals("850 m", Geo.formatDistance(850.4))
        assertEquals("12.4 km", Geo.formatDistance(12_400.0))
        assertEquals(0.0, Geo.distanceMeters(GeoPoint(-15.0, -70.0), GeoPoint(-15.0, -70.0)), 0.001)
    }

    @Test
    fun `permiso bloqueado manda a Ajustes y al volver con permiso ubica solo`() = runTest(mainDispatcherRule.dispatcher) {
        val location = FakeLocationProvider(result = LocationResult.Found(Geo.PUNO_CENTER))
        val vm = mapViewModel(location)
        advanceUntilIdle()
        vm.onPermissionResult(granted = false, canAskAgain = false)
        assertEquals(LocationStatus.PERMISSION_BLOCKED, vm.uiState.value.locationStatus)

        vm.onReturnFromSettings() // volvió sin cambiar nada
        advanceUntilIdle()
        assertEquals(LocationStatus.PERMISSION_BLOCKED, vm.uiState.value.locationStatus)
        assertEquals(0, location.calls)

        location.permission = true
        vm.onReturnFromSettings()
        advanceUntilIdle()
        assertEquals(LocationStatus.FOUND, vm.uiState.value.locationStatus)
    }

    @Test
    fun `la posicion del mapa se conserva al salir y volver a la pantalla`() = runTest(mainDispatcherRule.dispatcher) {
        val savedState = SavedStateHandle()
        val sillustaniView = MapCamera(GeoPoint(-15.7208, -70.1578), 16.0)
        assertEquals(MapCamera.INITIAL, mapViewModel(FakeLocationProvider(), savedState).camera)
        mapViewModel(FakeLocationProvider(), savedState).onCameraChanged(sillustaniView)
        assertEquals(sillustaniView, mapViewModel(FakeLocationProvider(), savedState).camera)
    }

    @Test
    fun `lejos de Puno se avisa y el mapa no se mueve de la ciudad`() = runTest(mainDispatcherRule.dispatcher) {
        val lima = GeoPoint(-12.0464, -77.0428)
        val vm = mapViewModel(FakeLocationProvider(permission = true, result = LocationResult.Found(lima)))
        advanceUntilIdle()
        vm.locate()
        advanceUntilIdle()
        val state = vm.uiState.value
        assertEquals(LocationStatus.FOUND, state.locationStatus)
        assertTrue(state.farFromPunoMeters!! > 800_000)
        assertNull(state.moveTo)
    }

    @Test
    fun `el recorrido de un itinerario muestra solo sus paradas numeradas y en orden`() = runTest(mainDispatcherRule.dispatcher) {
        val paradas = listOf(
            tripStop(1, 1).copy(place = sillustani),
            tripStop(2, 2).copy(place = sinCoordenadas),
            tripStop(3, 3).copy(place = uros),
            tripStop(4, 4).copy(place = hostal, published = false),
        )
        val trips = FakeTripRepository().apply { this.trips[7] = Trip(7, "Lago y chullpas", LocalDate.of(2027, 1, 16), null, 4, paradas) }
        val vm = MapViewModel(catalog, FakeLocationProvider(), trips, SavedStateHandle(mapOf(MapViewModel.TRIP_ARG to 7)))
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.isTripRoute)
        assertEquals("Lago y chullpas", state.tripName)
        // Sin coordenadas y sin publicar no salen; el número es el del itinerario, no el de la lista.
        assertEquals(listOf(2 to 1, 1 to 3), state.visiblePlaces.map { it.place.id to it.order })
        assertEquals(2, state.stopsOffMap)
        assertTrue(vm.shouldFitRoute)

        val inexistente = MapViewModel(catalog, FakeLocationProvider(), trips, SavedStateHandle(mapOf(MapViewModel.TRIP_ARG to 99)))
        advanceUntilIdle()
        assertTrue(inexistente.uiState.value.places is UiState.Error)

        // La pestaña Mapa no cambia: todos los lugares con coordenadas, sin números.
        val tab = mapViewModel(FakeLocationProvider())
        advanceUntilIdle()
        assertFalse(tab.uiState.value.isTripRoute)
        assertEquals(3, tab.uiState.value.visiblePlaces.size)
        assertTrue(tab.uiState.value.visiblePlaces.all { it.order == null })
        assertFalse(tab.shouldFitRoute)
    }

    @Test
    fun `los puntos que se tapan forman un grupo y los demas quedan sueltos`() {
        val groups = groupNearby(listOf("a" to 0.0, "b" to 10.0, "c" to 100.0), radius = 30.0) { (_, x) -> x to 0.0 }
        assertEquals(listOf(listOf("a", "b"), listOf("c")), groups.map { group -> group.map { it.first } })
    }
}
