package pe.edu.unap.explorepuno.domain.repository

import pe.edu.unap.explorepuno.domain.model.SessionState
import pe.edu.unap.explorepuno.domain.model.User
import kotlinx.coroutines.flow.StateFlow

/** Módulo 1 · Usuarios y perfiles (I1). Los errores llegan como ApiException con mensaje en español. */
interface AuthRepository {
    val session: StateFlow<SessionState>

    /** Lee la sesión cifrada guardada y, si hay red, confirma con el servidor que sigue vigente. */
    suspend fun restoreSession()

    suspend fun login(email: String, password: String): Result<User>
    suspend fun register(name: String, email: String, password: String): Result<User>

    /** Cierra la sesión en el servidor y siempre la borra del dispositivo, aunque no haya red. */
    suspend fun logout()

    suspend fun refreshProfile(): Result<User>
    suspend fun updateName(name: String): Result<User>
    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit>
}
