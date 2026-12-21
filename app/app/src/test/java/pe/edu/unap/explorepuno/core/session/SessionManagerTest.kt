package pe.edu.unap.explorepuno.core.session

import pe.edu.unap.explorepuno.core.testing.InMemorySessionStorage
import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.model.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionManagerTest {
    private val user = User(id = 2, name = "Turista Demo", email = "turista@explorepuno.pe", role = Role.USUARIO, mustChangePassword = false)

    @Test
    fun `sin sesion guardada queda como visitante`() {
        val manager = SessionManager(InMemorySessionStorage())
        assertEquals(SessionState.Loading, manager.session.value)
        manager.restore()
        assertEquals(SessionState.Guest, manager.session.value)
        assertNull(manager.currentToken())
    }

    @Test
    fun `la sesion guardada se restaura al abrir la app`() {
        val storage = InMemorySessionStorage()
        SessionManager(storage).start("token-1", "2026-12-21T05:00:00Z", user)

        val reopened = SessionManager(storage)
        reopened.restore()
        assertEquals(SessionState.SignedIn(user), reopened.session.value)
        assertEquals("token-1", reopened.currentToken())
    }

    @Test
    fun `un 401 con el token actual cierra la sesion, uno viejo no`() {
        val storage = InMemorySessionStorage()
        val manager = SessionManager(storage)
        manager.start("token-nuevo", null, user)

        manager.onSessionExpired("token-viejo")
        assertTrue(manager.session.value is SessionState.SignedIn)

        manager.onSessionExpired("token-nuevo")
        assertEquals(SessionState.Guest, manager.session.value)
        assertNull(storage.stored)
    }

    @Test
    fun `actualizar el usuario conserva el token`() {
        val manager = SessionManager(InMemorySessionStorage())
        manager.start("token-1", null, user)
        manager.updateUser(user.copy(name = "Nuevo Nombre"))
        assertEquals("token-1", manager.currentToken())
        assertEquals("Nuevo Nombre", manager.currentUser()?.name)
    }
}
