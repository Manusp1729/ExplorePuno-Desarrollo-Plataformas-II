package pe.edu.unap.explorepuno.data.repository

import pe.edu.unap.explorepuno.core.common.dispatcher.IoDispatcher
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.core.network.ExplorePunoApi
import pe.edu.unap.explorepuno.core.network.apiCall
import pe.edu.unap.explorepuno.core.session.SessionManager
import pe.edu.unap.explorepuno.data.auth.remote.ChangePasswordRequest
import pe.edu.unap.explorepuno.data.auth.remote.LoginRequest
import pe.edu.unap.explorepuno.data.auth.remote.RegisterRequest
import pe.edu.unap.explorepuno.data.auth.remote.SessionDto
import pe.edu.unap.explorepuno.data.auth.remote.UpdateProfileRequest
import pe.edu.unap.explorepuno.data.mapper.toDomain
import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.model.User
import pe.edu.unap.explorepuno.domain.repository.AuthRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

class AuthRepositoryImpl @Inject constructor(
    private val api: ExplorePunoApi,
    private val sessionManager: SessionManager,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AuthRepository {
    override val session: StateFlow<SessionState> = sessionManager.session

    override suspend fun restoreSession() = withContext(ioDispatcher) {
        sessionManager.restore()
        if (sessionManager.currentToken() != null) {
            // Sin red se conserva la sesión guardada; si el servidor responde 401,
            // el AuthInterceptor ya la borró.
            refreshProfile()
        }
        Unit
    }

    override suspend fun login(email: String, password: String): Result<User> = withContext(ioDispatcher) {
        apiCall { api.login(LoginRequest(email.trim(), password)) }.mapCatching { startSession(it) }
    }

    override suspend fun register(name: String, email: String, password: String): Result<User> =
        withContext(ioDispatcher) {
            apiCall { api.register(RegisterRequest(name.trim(), email.trim(), password)) }
                .mapCatching { startSession(it) }
        }

    override suspend fun logout() = withContext(ioDispatcher) {
        if (sessionManager.currentToken() != null) {
            apiCall { api.logout() }
        }
        sessionManager.end()
    }

    override suspend fun refreshProfile(): Result<User> = withContext(ioDispatcher) {
        apiCall { api.getProfile().toDomain() }.onSuccess { sessionManager.updateUser(it) }
    }

    override suspend fun updateName(name: String): Result<User> = withContext(ioDispatcher) {
        apiCall { api.updateProfile(UpdateProfileRequest(name.trim())).toDomain() }
            .onSuccess { sessionManager.updateUser(it) }
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> =
        withContext(ioDispatcher) {
            apiCall { api.changePassword(ChangePasswordRequest(currentPassword, newPassword)) }.map {
                sessionManager.currentUser()?.let { user ->
                    sessionManager.updateUser(user.copy(mustChangePassword = false))
                }
                Unit
            }
        }

    private fun startSession(dto: SessionDto): User {
        val token = dto.token ?: throw ApiException.InvalidResponse()
        val user = dto.user?.toDomain() ?: throw ApiException.InvalidResponse()
        sessionManager.start(token, dto.expiresAt, user)
        return user
    }
}
