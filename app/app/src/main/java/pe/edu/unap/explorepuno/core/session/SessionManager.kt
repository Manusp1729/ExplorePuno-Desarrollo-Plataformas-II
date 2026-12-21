package pe.edu.unap.explorepuno.core.session

import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.model.User
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Única fuente de la sesión en la app. Lo usan el [pe.edu.unap.explorepuno.core.network.AuthInterceptor]
 * (para el token) y las pantallas (para saber si hay usuario y su rol).
 * Ocultar botones según el rol es solo comodidad: el control de acceso real lo hace el servidor.
 */
@Singleton
class SessionManager @Inject constructor(
    private val storage: SessionStorage,
) {
    private val state = MutableStateFlow<SessionState>(SessionState.Loading)
    val session: StateFlow<SessionState> = state.asStateFlow()

    @Volatile
    private var token: String? = null

    /** Lee la sesión guardada. Se llama una vez al abrir la app, fuera del hilo principal. */
    fun restore() {
        val stored = runCatching { storage.read() }.getOrNull()
        token = stored?.token
        state.value = stored?.let { SessionState.SignedIn(it.toUser()) } ?: SessionState.Guest
    }

    fun currentToken(): String? = token

    fun currentUser(): User? = (state.value as? SessionState.SignedIn)?.user

    fun start(token: String, expiresAt: String?, user: User) {
        storage.write(user.toStored(token, expiresAt))
        this.token = token
        state.value = SessionState.SignedIn(user)
    }

    /** Actualiza los datos del usuario (por ejemplo, después de editar el perfil) sin cambiar el token. */
    fun updateUser(user: User) {
        val current = token ?: return
        val expiresAt = runCatching { storage.read()?.expiresAt }.getOrNull()
        storage.write(user.toStored(current, expiresAt))
        state.value = SessionState.SignedIn(user)
    }

    fun end() {
        storage.clear()
        token = null
        state.value = SessionState.Guest
    }

    /** El servidor rechazó [rejectedToken]: si sigue siendo el actual, se cierra la sesión local. */
    fun onSessionExpired(rejectedToken: String) {
        if (token == rejectedToken) end()
    }
}

private fun StoredSession.toUser() = User(
    id = userId,
    name = name,
    email = email,
    role = Role.from(role),
    mustChangePassword = mustChangePassword,
)

private fun User.toStored(token: String, expiresAt: String?) = StoredSession(
    token = token,
    expiresAt = expiresAt,
    userId = id,
    name = name,
    email = email,
    role = role.name,
    mustChangePassword = mustChangePassword,
)
