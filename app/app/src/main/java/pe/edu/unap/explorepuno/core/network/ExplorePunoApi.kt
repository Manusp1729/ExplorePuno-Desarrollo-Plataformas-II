package pe.edu.unap.explorepuno.core.network

import pe.edu.unap.explorepuno.data.auth.remote.ChangePasswordRequest
import pe.edu.unap.explorepuno.data.auth.remote.LoginRequest
import pe.edu.unap.explorepuno.data.auth.remote.MessageDto
import pe.edu.unap.explorepuno.data.auth.remote.RegisterRequest
import pe.edu.unap.explorepuno.data.auth.remote.SessionDto
import pe.edu.unap.explorepuno.data.auth.remote.UpdateProfileRequest
import pe.edu.unap.explorepuno.data.auth.remote.UserDto
import pe.edu.unap.explorepuno.data.category.remote.CategoryListDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Rutas de I1 del backend (base `/api/v1/`, ver backend/docs/openapi.yaml).
 * Cada integrante crea su propia interfaz para su módulo (LugaresApi, ItinerariosApi, ...) y la
 * provee en di/NetworkModule.kt con `retrofit.create(...)`; el token se agrega solo.
 */
interface ExplorePunoApi {
    @POST("auth/registro")
    suspend fun register(@Body body: RegisterRequest): SessionDto

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): SessionDto

    @POST("auth/logout")
    suspend fun logout(): retrofit2.Response<Unit>

    @GET("auth/perfil")
    suspend fun getProfile(): UserDto

    @PATCH("auth/perfil")
    suspend fun updateProfile(@Body body: UpdateProfileRequest): UserDto

    @PATCH("auth/clave")
    suspend fun changePassword(@Body body: ChangePasswordRequest): MessageDto

    @GET("categorias")
    suspend fun getCategories(@Query("tipo") type: String? = null): CategoryListDto
}
