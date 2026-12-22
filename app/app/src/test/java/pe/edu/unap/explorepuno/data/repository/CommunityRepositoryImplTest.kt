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
import pe.edu.unap.explorepuno.data.remote.api.CommunityApi
import pe.edu.unap.explorepuno.domain.model.RecommendationRule
import pe.edu.unap.explorepuno.domain.model.ReviewListFilter
import pe.edu.unap.explorepuno.domain.model.ReviewOrder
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
        server.enqueue(json(200, """{"datos":[{"id":1,"calificacion":5,"comentario":"Bien","autor":"Ana","propia":false,"creadoEn":"2026-12-20T15:00:00.000Z"},
            {"id":2,"calificacion":9,"comentario":"inválida"}],"pagina":1,"tamano":10,"total":12,"promedio":4.5,"totalResenas":12,
            "distribucion":{"1":0,"2":0,"3":0,"4":6,"5":6,"9":1},
            "miResena":{"id":3,"calificacion":1,"comentario":"x","autor":"Yo","propia":true,"estado":"OCULTA","motivoModeracion":"Fuera de tema"}}"""))
        val page = repository.reviews(7).getOrThrow()
        assertEquals("/api/v1/lugares/7/resenas?pagina=1&tamano=10&orden=recientes", server.takeRequest().path)
        assertEquals(listOf(1), page.reviews.map { it.id })
        assertEquals(java.time.Instant.parse("2026-12-20T15:00:00Z"), page.reviews[0].createdAt)
        assertNull("sin fecha del servidor no se inventa una", page.mine!!.createdAt)
        assertEquals(4.5, page.average!!, 0.001)
        assertEquals(mapOf(1 to 0, 2 to 0, 3 to 0, 4 to 6, 5 to 6), page.distribution)
        assertTrue(page.hasMore)
        assertTrue(page.mine!!.isHidden)
        assertEquals("Fuera de tema", page.mine!!.moderationReason)
    }

    @Test
    fun `el orden y las estrellas viajan en la consulta`() = runBlocking {
        server.enqueue(json(200, """{"datos":[],"pagina":2,"total":0,"totalResenas":3}"""))
        repository.reviews(7, 2, ReviewListFilter(ReviewOrder.WORST, stars = 2)).getOrThrow()
        assertEquals("/api/v1/lugares/7/resenas?pagina=2&tamano=10&orden=peores&calificacion=2", server.takeRequest().path)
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
