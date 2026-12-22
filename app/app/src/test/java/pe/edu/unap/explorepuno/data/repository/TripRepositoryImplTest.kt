package pe.edu.unap.explorepuno.data.repository

import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.data.remote.api.ItinerariesApi
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Camino app → Retrofit → servidor simulado con las respuestas de /itinerarios (I3). */
class TripRepositoryImplTest {
    private val server = MockWebServer()
    private lateinit var repository: TripRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .client(OkHttpClient.Builder().readTimeout(2, TimeUnit.SECONDS).build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ItinerariesApi::class.java)
        repository = TripRepositoryImpl(api, Dispatchers.IO)
    }

    @After
    fun tearDown() = server.close()

    private fun json(code: Int, body: String) =
        MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)

    private fun parada(id: Int, orden: Int, lugar: Int) =
        """{"id":$id,"orden":$orden,"nota":null,"visitado":false,"publicado":true,
            "lugar":{"id":$lugar,"tipo":"ATRACTIVO","nombre":"Lugar $lugar","latitud":-15.8,"longitud":-70.0}}"""

    @Test
    fun `crear envia nombre y fecha ISO y lee las paradas en orden`() = runBlocking {
        server.enqueue(json(201, """{"id":5,"nombre":"Ruta","fecha":"2027-01-16","notas":null,"totalParadas":2,
            "paradas":[${parada(8, 2, 3)},${parada(7, 1, 2)}]}"""))
        val trip = repository.create("  Ruta ", LocalDate.of(2027, 1, 16)).getOrThrow()
        val request = server.takeRequest()
        assertEquals("/api/v1/itinerarios", request.path)
        assertEquals("""{"nombre":"Ruta","fecha":"2027-01-16"}""", request.body.readUtf8())
        assertEquals(LocalDate.of(2027, 1, 16), trip.date)
        assertEquals(listOf(7, 8), trip.stops.map { it.id })
    }

    @Test
    fun `reordenar manda todos los ids y quitar usa DELETE con la parada`() = runBlocking {
        server.enqueue(json(200, """{"id":5,"nombre":"Ruta","fecha":"2027-01-16","paradas":[]}"""))
        repository.reorder(5, listOf(8, 7)).getOrThrow()
        val put = server.takeRequest()
        assertEquals("PUT", put.method)
        assertEquals("/api/v1/itinerarios/5/orden", put.path)
        assertEquals("""{"paradas":[8,7]}""", put.body.readUtf8())

        server.enqueue(json(200, """{"id":5,"nombre":"Ruta","fecha":"2027-01-16","paradas":[]}"""))
        repository.removeStop(5, 7).getOrThrow()
        val delete = server.takeRequest()
        assertEquals("DELETE", delete.method)
        assertEquals("/api/v1/itinerarios/5/paradas/7", delete.path)
    }

    @Test
    fun `eliminar acepta 204 y un itinerario ajeno llega como 404`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(204))
        assertTrue(repository.delete(5).isSuccess)

        server.enqueue(json(404, """{"error":{"codigo":"NO_ENCONTRADO","mensaje":"Itinerario no encontrado"}}"""))
        val error = repository.get(1).exceptionOrNull() as ApiException.Http
        assertEquals(404, error.status)
        assertEquals("Itinerario no encontrado", error.message)

        server.enqueue(json(404, """{"error":{"codigo":"NO_ENCONTRADO","mensaje":"Itinerario no encontrado"}}"""))
        assertEquals(404, (repository.delete(1).exceptionOrNull() as ApiException.Http).status)
    }

    @Test
    fun `una fecha invalida del servidor es respuesta invalida`() = runBlocking {
        server.enqueue(json(200, """{"id":5,"nombre":"Ruta","fecha":"mañana"}"""))
        assertTrue(repository.get(5).exceptionOrNull() is ApiException.InvalidResponse)
    }

    @Test
    fun `las notas viajan en el cuerpo y una nota vacia la borra`() = runBlocking {
        val reply = """{"id":5,"nombre":"Ruta","fecha":"2027-01-16","notas":"Salir a las 7","paradas":[]}"""
        repeat(4) { server.enqueue(json(200, reply)) }
        val date = LocalDate.of(2027, 1, 16)

        assertEquals("Salir a las 7", repository.update(5, "Ruta", date, " Salir a las 7 ").getOrThrow().notes)
        assertEquals("""{"nombre":"Ruta","fecha":"2027-01-16","notas":"Salir a las 7"}""", server.takeRequest().body.readUtf8())
        repository.update(5, "Ruta", date, "").getOrThrow()
        assertEquals("""{"nombre":"Ruta","fecha":"2027-01-16","notas":""}""", server.takeRequest().body.readUtf8())
        repository.setNote(5, 7, " ").getOrThrow()
        assertEquals("""{"nota":""}""", server.takeRequest().body.readUtf8())
        repository.setVisited(5, 7, true).getOrThrow()
        assertEquals("""{"visitado":true}""", server.takeRequest().body.readUtf8())
    }

    @Test
    fun `la agenda lee la portada y el avance de cada itinerario`() = runBlocking {
        server.enqueue(json(200, """{"datos":[{"id":5,"nombre":"Ruta","fecha":"2027-01-16","totalParadas":3,"totalVisitadas":1,
            "portada":"https://example.org/uros.jpg"},{"id":6,"nombre":"Otra","fecha":"2027-01-17","totalParadas":0}]}"""))
        val (first, second) = repository.list().getOrThrow()
        assertEquals(1, first.visitedCount)
        assertEquals("https://example.org/uros.jpg", first.coverUrl)
        assertEquals(0, second.visitedCount)
        assertEquals(null, second.coverUrl)
    }
}
