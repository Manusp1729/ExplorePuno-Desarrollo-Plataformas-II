package pe.edu.unap.explorepuno.data.remote.api

import pe.edu.unap.explorepuno.data.remote.dto.ChangePasswordRequest
import pe.edu.unap.explorepuno.data.remote.dto.LoginRequest
import pe.edu.unap.explorepuno.data.remote.dto.MessageDto
import pe.edu.unap.explorepuno.data.remote.dto.RegisterRequest
import pe.edu.unap.explorepuno.data.remote.dto.SessionDto
import pe.edu.unap.explorepuno.data.remote.dto.UpdateProfileRequest
import pe.edu.unap.explorepuno.data.remote.dto.UserDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST

/** Módulo 1 (I1): registro, sesión y perfil. Rutas `/api/v1/auth/...` (backend/src/routes/auth.js). */
interface AuthApi {
    @POST("auth/registro")
    suspend fun register(@Body body: RegisterRequest): SessionDto

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): SessionDto

    @POST("auth/logout")
    suspend fun logout(): Response<Unit>

    @GET("auth/perfil")
    suspend fun getProfile(): UserDto

    @PATCH("auth/perfil")
    suspend fun updateProfile(@Body body: UpdateProfileRequest): UserDto

    @PATCH("auth/clave")
    suspend fun changePassword(@Body body: ChangePasswordRequest): MessageDto
}
