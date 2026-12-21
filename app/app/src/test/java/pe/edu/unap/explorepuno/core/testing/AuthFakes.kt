package pe.edu.unap.explorepuno.core.testing

import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.model.User
import pe.edu.unap.explorepuno.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow

/** Repositorio de sesión falso: cada resultado se configura en la prueba. */
class FakeAuthRepository(
    initialSession: SessionState = SessionState.Guest,
    var loginResult: Result<User> = Result.failure(ApiException.Network()),
    var registerResult: Result<User> = Result.failure(ApiException.Network()),
    var updateNameResult: Result<User>? = null,
    var changePasswordResult: Result<Unit> = Result.success(Unit),
) : AuthRepository {
    override val session = MutableStateFlow(initialSession)
    var loginCalls = 0
    var registerCalls = 0
    var changePasswordCalls = 0
    var logoutCalls = 0

    override suspend fun restoreSession() = Unit

    override suspend fun login(email: String, password: String): Result<User> {
        loginCalls++
        return loginResult.onSuccess { session.value = SessionState.SignedIn(it) }
    }

    override suspend fun register(name: String, email: String, password: String): Result<User> {
        registerCalls++
        return registerResult.onSuccess { session.value = SessionState.SignedIn(it) }
    }

    override suspend fun logout() {
        logoutCalls++
        session.value = SessionState.Guest
    }

    override suspend fun refreshProfile(): Result<User> =
        (session.value as? SessionState.SignedIn)?.let { Result.success(it.user) }
            ?: Result.failure(ApiException.Http(401, "NO_AUTENTICADO", "Debes iniciar sesión"))

    override suspend fun updateName(name: String): Result<User> {
        val result = updateNameResult
            ?: (session.value as? SessionState.SignedIn)?.let { Result.success(it.user.copy(name = name.trim())) }
            ?: Result.failure(ApiException.Network())
        return result.onSuccess { session.value = SessionState.SignedIn(it) }
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        changePasswordCalls++
        return changePasswordResult.onSuccess {
            val current = session.value
            if (current is SessionState.SignedIn) {
                session.value = SessionState.SignedIn(current.user.copy(mustChangePassword = false))
            }
        }
    }
}
