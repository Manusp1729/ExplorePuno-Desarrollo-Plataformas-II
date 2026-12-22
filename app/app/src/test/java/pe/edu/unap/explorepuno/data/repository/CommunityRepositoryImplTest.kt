package pe.edu.unap.explorepuno.data.repository

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.core.network.CommunityApi
import pe.edu.unap.explorepuno.domain.model.RecommendationRule
import pe.edu.unap.explorepuno.domain.model.ReportReason
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Camino app → Retrofit → servidor simulado con las respuestas de I4. */
class CommunityRepositoryImplTest {
    private val server = MockWebServer()
    private lateinit var repository: CommunityRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .client(OkHttpClient.Builder().readTimeout(2, TimeUnit.SECONDS).build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CommunityApi::class.java)
        repository = CommunityRepositoryImpl(api, Dispatchers.IO)
    }

    @After
    fun tearDown() = server.close()

    private fun json(code: Int, body: String) =
        MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)

    @Test
    fun `lee las resenas, el promedio y la propia oculta con su motivo`() = runBlocking {
        server.enqueue(json(200, """{"datos":[{"id":1,"calificacion":5,"comentario":"Bien","autor":"Ana","propia":false},
            {"id":2,"calificacion":9,"comentario":"inválida"}],"pagina":1,"tamano":10,"total":12,"promedio":4.5,"totalResenas":12,
            "miResena":{"id":3,"calificacion":1,"comentario":"x","autor":"Yo","propia":true,"estado":"OCULTA","motivoModeracion":"Fuera de tema"}}"""))
        val page = repository.reviews(7).getOrThrow()
        assertEquals("/api/v1/lugares/7/resenas?pagina=1&tamano=10", server.takeRequest().path)
        assertEquals(listOf(1), page.reviews.map { it.id })
        assertEquals(4.5, page.average!!, 0.001)
        assertTrue(page.hasMore)
        assertTrue(page.mine!!.isHidden)
        assertEquals("Fuera de tema", page.mine!!.moderationReason)
    }

    @Test
    fun `publicar manda calificacion y comentario y una repetida llega como 409`() = runBlocking {
        server.enqueue(json(201, """{"resena":{"id":9,"calificacion":4,"comentario":"Muy bien","autor":"Yo","propia":true},"promedio":4.0,"totalResenas":1}"""))
        val result = repository.createReview(7, 4, "  Muy bien ").getOrThrow()
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("""{"calificacion":4,"comentario":"Muy bien"}""", request.body.readUtf8())
        assertEquals(9, result.review.id)

        server.enqueue(json(409, """{"error":{"codigo":"RESENA_REPETIDA","mensaje":"Ya calificaste este lugar. Puedes editar tu reseña."}}"""))
        val error = repository.createReview(7, 4, "Otra vez").exceptionOrNull() as ApiException.Http
        assertEquals(409, error.status)
        assertEquals("RESENA_REPETIDA", error.codigo)
    }

    @Test
    fun `reportar manda el motivo, omite el detalle vacio y lee la marca del servidor`() = runBlocking {
        server.enqueue(json(201, """{"resenaId":2,"reportada":true}"""))
        repository.reportReview(2, ReportReason.OFF_TOPIC, "  ").getOrThrow()
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/v1/resenas/2/reportes", request.path)
        assertEquals("""{"motivo":"FUERA_DE_TEMA"}""", request.body.readUtf8())

        server.enqueue(json(409, """{"error":{"codigo":"REPORTE_REPETIDO","mensaje":"Ya reportaste esta reseña."}}"""))
        assertEquals(409, (repository.reportReview(2, ReportReason.SPAM, "").exceptionOrNull() as ApiException.Http).status)

        server.enqueue(json(200, """{"datos":[{"id":2,"calificacion":4,"reportada":true},{"id":3,"calificacion":4}]}"""))
        assertEquals(listOf(true, false), repository.reviews(7).getOrThrow().reviews.map { it.isReported })
    }

    @Test
    fun `favoritos usa PUT y DELETE y refleja los ids`() = runBlocking {
        server.enqueue(json(200, """{"datos":[{"id":4,"tipo":"ATRACTIVO","nombre":"Sillustani"}]}"""))
        repository.favorites().getOrThrow()
        server.takeRequest()
        assertEquals(setOf(4), repository.favoriteIds.value)

        server.enqueue(json(201, """{"lugarId":2,"favorito":true}"""))
        repository.setFavorite(2, true).getOrThrow()
        assertEquals("PUT", server.takeRequest().method)
        server.enqueue(MockResponse().setResponseCode(204))
        repository.setFavorite(4, false).getOrThrow()
        val delete = server.takeRequest()
        assertEquals("DELETE", delete.method)
        assertEquals("/api/v1/favoritos/4", delete.path)
        assertEquals(setOf(2), repository.favoriteIds.value)

        server.enqueue(json(404, """{"error":{"codigo":"NO_ENCONTRADO","mensaje":"Lugar no encontrado"}}"""))
        assertTrue(repository.setFavorite(99, true).isFailure)
        assertEquals(setOf(2), repository.favoriteIds.value)
    }

    @Test
    fun `recomendaciones traen la regla y el motivo, y se descarta una regla desconocida`() = runBlocking {
        server.enqueue(json(200, """{"datos":[
            {"lugar":{"id":5,"tipo":"ATRACTIVO","nombre":"Cutimbo"},"regla":"CATEGORIA_FAVORITA","motivo":"Como Sillustani"},
            {"lugar":{"id":6,"tipo":"ATRACTIVO","nombre":"Otro"},"regla":"NUEVA_REGLA","motivo":"?"}],
            "reglas":[{"regla":"CERCANIA","descripcion":"En el teléfono"}]}"""))
        val recs = repository.recommendations(5).getOrThrow()
        assertEquals("/api/v1/recomendaciones?tamano=5", server.takeRequest().path)
        assertEquals(listOf(5), recs.items.map { it.place.id })
        assertEquals(RecommendationRule.FAVORITE_CATEGORY, recs.items[0].rule)
        assertEquals(RecommendationRule.NEARBY, recs.rules[0].rule)
        assertNull(recs.items.firstOrNull { it.rule == RecommendationRule.CATALOG })
    }
}
