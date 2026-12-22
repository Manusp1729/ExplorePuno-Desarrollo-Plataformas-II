package pe.edu.unap.explorepuno.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.data.remote.api.CatalogApi
import pe.edu.unap.explorepuno.domain.model.CatalogFilter
import pe.edu.unap.explorepuno.domain.model.ChangeRequestDraft
import pe.edu.unap.explorepuno.domain.model.ChangeRequestStatus
import pe.edu.unap.explorepuno.domain.model.PlaceType
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Camino completo app → Retrofit → servidor simulado con las respuestas reales del backend de I2. */
class CatalogRepositoryImplTest {
    private val server = MockWebServer()
    private lateinit var repository: CatalogRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .client(OkHttpClient.Builder().readTimeout(2, TimeUnit.SECONDS).build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CatalogApi::class.java)
        repository = CatalogRepositoryImpl(api, Dispatchers.IO)
    }

    @After
    fun tearDown() = server.close()

    private fun json(code: Int, body: String) =
        MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)

    private val lugar = """
        {"id":3,"tipo":"ATRACTIVO","nombre":"Isla Amantaní",
         "categoria":{"id":1,"nombre":"Islas","slug":"islas"},"distrito":"Amantaní",
         "latitud":-15.66,"longitud":-69.72,"imagenPrincipal":null,"promedio":null,"totalResenas":0,"esDemo":true}
    """.trimIndent()

    @Test
    fun `buscar envia filtros y pagina y descarta lugares sin datos minimos`() = runBlocking {
        server.enqueue(json(200, """{"datos":[$lugar,{"id":9,"tipo":"OTRO","nombre":"x"}],"pagina":2,"tamano":20,"total":41}"""))

        val page = repository.searchPlaces(
            CatalogFilter(query = "  amantani ", type = PlaceType.ATRACTIVO, categorySlug = "islas"),
            page = 2,
        ).getOrThrow()

        val request = server.takeRequest()
        assertEquals("/api/v1/lugares?q=amantani&tipo=ATRACTIVO&categoria=islas&pagina=2&tamano=20", request.path)
        assertEquals(listOf("Isla Amantaní"), page.places.map { it.name })
        assertEquals("islas", page.places.first().category?.slug)
        assertTrue(page.hasMore)
    }

    @Test
    fun `sin filtros no manda parametros vacios`() = runBlocking {
        server.enqueue(json(200, """{"datos":[],"pagina":1,"tamano":20,"total":0}"""))
        val page = repository.searchPlaces(CatalogFilter(query = "   ")).getOrThrow()
        assertEquals("/api/v1/lugares?pagina=1&tamano=20", server.takeRequest().path)
        assertFalse(page.hasMore)
    }

    @Test
    fun `un lugar oculto responde 404 con el mensaje del servidor`() = runBlocking {
        server.enqueue(json(404, """{"error":{"codigo":"NO_ENCONTRADO","mensaje":"Lugar no encontrado"}}"""))
        val error = repository.getPlace(5).exceptionOrNull()
        assertTrue(error is ApiException.Http)
        assertEquals("Lugar no encontrado", error!!.message)
    }

    @Test
    fun `mis negocios trae las solicitudes con nombres en espanol`() = runBlocking {
        val negocio = lugar.replace("\"ATRACTIVO\"", "\"NEGOCIO\"").dropLast(1) +
            ""","descripcion":"Restaurante frente al lago","telefono":"951000111","estado":"PUBLICADO",
               "solicitudes":[{"id":4,"cambios":{"telefono":"951 222 333"},"estado":"RECHAZADA","motivoRechazo":"Número no verificado"}]}"""
        server.enqueue(json(200, """{"datos":[$negocio]}"""))

        val business = repository.getMyBusinesses().getOrThrow().single()
        assertEquals("951000111", business.detail.phone)
        val request = business.requests.single()
        assertEquals(ChangeRequestStatus.RECHAZADA, request.status)
        assertEquals(mapOf("Teléfono" to "951 222 333"), request.changes)
        assertEquals("Número no verificado", request.rejectionReason)
    }

    @Test
    fun `la solicitud solo envia los campos que cambian y un 409 llega como error`() = runBlocking {
        server.enqueue(json(201, """{"id":7,"cambios":{"horario":"9 a 18"},"estado":"PENDIENTE"}"""))
        val created = repository.sendChangeRequest(11, ChangeRequestDraft(schedule = "9 a 18")).getOrThrow()
        val request = server.takeRequest()
        assertEquals("/api/v1/negocios/11/solicitudes", request.path)
        assertEquals("""{"horario":"9 a 18"}""", request.body.readUtf8())
        assertEquals(ChangeRequestStatus.PENDIENTE, created.status)

        server.enqueue(json(409, """{"error":{"codigo":"SOLICITUD_PENDIENTE","mensaje":"Ya hay una solicitud pendiente para este negocio."}}"""))
        val error = repository.sendChangeRequest(11, ChangeRequestDraft(phone = "951")).exceptionOrNull() as ApiException.Http
        assertEquals(409, error.status)
        assertEquals("SOLICITUD_PENDIENTE", error.codigo)
    }
}
