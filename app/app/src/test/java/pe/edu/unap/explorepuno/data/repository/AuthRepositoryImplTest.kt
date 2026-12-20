package pe.edu.unap.explorepuno.data.repository

import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.core.network.AuthInterceptor
import pe.edu.unap.explorepuno.core.network.ExplorePunoApi
import pe.edu.unap.explorepuno.core.session.SessionManager
import pe.edu.unap.explorepuno.core.testing.InMemorySessionStorage
import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.model.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Prueba el camino completo app → Retrofit → OkHttp → servidor simulado, incluido el token. */
class AuthRepositoryImplTest {
    private val server = MockWebServer()
    private val storage = InMemorySessionStorage()
    private val sessionManager = SessionManager(storage)
    private lateinit var repository: AuthRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .readTimeout(2, TimeUnit.SECONDS)
            .build()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ExplorePunoApi::class.java)
        sessionManager.restore()
        repository = AuthRepositoryImpl(api, sessionManager, Dispatchers.IO)
    }

    @After
    fun tearDown() = server.shutdown()

    private fun json(code: Int, body: String) =
        MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body)

    private val sessionJson = """
        {"token":"jwt-123","expiraEn":"2026-12-21T05:00:00.000Z",
         "usuario":{"id":2,"nombre":"Turista Demo","correo":"turista@explorepuno.pe","rol":"USUARIO",
                    "activo":true,"debeCambiarClave":false}}
    """.trimIndent()

    @Test
    fun `login guarda la sesion y las siguientes solicitudes llevan el token`() = runBlocking {
        server.enqueue(json(200, sessionJson))
        server.enqueue(json(200, """{"id":2,"nombre":"Turista Demo","correo":"turista@explorepuno.pe","rol":"USUARIO"}"""))

        val user = repository.login(" turista@explorepuno.pe ", "ExplorePuno2026").getOrThrow()
        assertEquals(Role.USUARIO, user.role)
        assertEquals("jwt-123", storage.stored?.token)

        val login = server.takeRequest()
        assertEquals("/api/v1/auth/login", login.path)
        assertTrue(login.body.readUtf8().contains("\"correo\":\"turista@explorepuno.pe\""))
        assertNull(login.getHeader("Authorization"))

        repository.refreshProfile().getOrThrow()
        assertEquals("Bearer jwt-123", server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `credenciales incorrectas devuelven el mensaje del servidor`() = runBlocking {
        server.enqueue(json(401, """{"error":{"codigo":"NO_AUTENTICADO","mensaje":"Correo o contraseña incorrectos"}}"""))
        val error = repository.login("turista@explorepuno.pe", "mala").exceptionOrNull()
        assertTrue(error is ApiException.Http)
        assertEquals("Correo o contraseña incorrectos", error?.message)
        assertEquals(SessionState.Guest, sessionManager.session.value)
    }

    @Test
    fun `errores de validacion llegan por campo`() = runBlocking {
        server.enqueue(
            json(
                400,
                """{"error":{"codigo":"VALIDACION","mensaje":"Hay datos inválidos","detalles":[{"campo":"correo","mensaje":"El correo no tiene un formato válido"}]}}""",
            ),
        )
        val error = repository.register("Lucía", "x", "Titicaca2026").exceptionOrNull() as ApiException.Http
        assertEquals(400, error.status)
        assertEquals("El correo no tiene un formato válido", error.fieldErrors["correo"])
    }

    @Test
    fun `un 401 con sesion abierta la cierra y vuelve a visitante`() = runBlocking {
        sessionManager.start("jwt-vencido", null, User(2, "T", "t@e.pe", Role.USUARIO, false))
        server.enqueue(json(401, """{"error":{"codigo":"NO_AUTENTICADO","mensaje":"La sesión no es válida o ya venció"}}"""))

        val result = repository.refreshProfile()
        assertTrue(result.isFailure)
        assertEquals(SessionState.Guest, sessionManager.session.value)
        assertNull(storage.stored)
    }

    @Test
    fun `sin servidor o con respuesta invalida no se cae (CA-09)`() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        assertTrue(repository.login("turista@explorepuno.pe", "x").exceptionOrNull() is ApiException.Network)

        server.enqueue(json(200, "esto no es json"))
        assertTrue(repository.login("turista@explorepuno.pe", "x").exceptionOrNull() is ApiException.InvalidResponse)

        server.enqueue(json(200, """{"token":null,"usuario":null}"""))
        assertTrue(repository.login("turista@explorepuno.pe", "x").exceptionOrNull() is ApiException.InvalidResponse)
        assertEquals(SessionState.Guest, sessionManager.session.value)
    }

    @Test
    fun `logout borra la sesion aunque el servidor no responda`() = runBlocking {
        sessionManager.start("jwt-123", null, User(2, "T", "t@e.pe", Role.USUARIO, false))
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        repository.logout()
        assertEquals(SessionState.Guest, sessionManager.session.value)
        assertNull(storage.stored)
    }
}
