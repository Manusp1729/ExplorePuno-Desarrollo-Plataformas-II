package pe.edu.unap.explorepuno.data.remote.api

import pe.edu.unap.explorepuno.data.remote.dto.AdminCategoryDto
import pe.edu.unap.explorepuno.data.remote.dto.AdminCategoryListDto
import pe.edu.unap.explorepuno.data.remote.dto.AdminPlacePageDto
import pe.edu.unap.explorepuno.data.remote.dto.AdminReviewPageDto
import pe.edu.unap.explorepuno.data.remote.dto.AdminUserPageDto
import pe.edu.unap.explorepuno.data.remote.dto.CategoryChangeBody
import pe.edu.unap.explorepuno.data.remote.dto.ChangeRequestPageDto
import pe.edu.unap.explorepuno.data.remote.dto.ModerationBody
import pe.edu.unap.explorepuno.data.remote.dto.NewCategoryBody
import pe.edu.unap.explorepuno.data.remote.dto.PlaceStatusBody
import pe.edu.unap.explorepuno.data.remote.dto.RequestDecisionBody
import pe.edu.unap.explorepuno.data.remote.dto.TemporaryPasswordDto
import pe.edu.unap.explorepuno.data.remote.dto.UserChangeBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Módulo 8, administración (RF-14). Todas estas rutas exigen rol ADMIN en el servidor:
 * con otro rol responden 403 aunque alguien llame a la API sin usar la app (CA-08).
 */
interface AdminApi {
    // Usuarios, roles y recuperación de cuenta (I1).
    @GET("admin/usuarios")
    suspend fun users(
        @Query("q") query: String?,
        @Query("pagina") page: Int = 1,
        @Query("tamano") size: Int = MAX_PAGE,
    ): AdminUserPageDto

    @PATCH("admin/usuarios/{id}")
    suspend fun updateUser(@Path("id") id: Int, @Body body: UserChangeBody): Response<Unit>

    @POST("admin/usuarios/{id}/clave-temporal")
    suspend fun temporaryPassword(@Path("id") id: Int): TemporaryPasswordDto

    // Moderación de reseñas (I4).
    @GET("admin/resenas")
    suspend fun reviews(
        @Query("estado") status: String?,
        @Query("pagina") page: Int = 1,
        @Query("tamano") size: Int = MAX_PAGE,
    ): AdminReviewPageDto

    @PATCH("admin/resenas/{id}")
    suspend fun moderateReview(@Path("id") id: Int, @Body body: ModerationBody): Response<Unit>

    // Solicitudes de cambio de los responsables de negocio (I2).
    @GET("admin/solicitudes")
    suspend fun requests(
        @Query("estado") status: String? = "PENDIENTE",
        @Query("pagina") page: Int = 1,
        @Query("tamano") size: Int = MAX_PAGE,
    ): ChangeRequestPageDto

    @PATCH("admin/solicitudes/{id}")
    suspend fun reviewRequest(@Path("id") id: Int, @Body body: RequestDecisionBody): Response<Unit>

    // Catálogo y categorías (I2 e I1).
    @GET("admin/lugares")
    suspend fun places(@Query("pagina") page: Int = 1, @Query("tamano") size: Int = MAX_PAGE): AdminPlacePageDto

    @PATCH("admin/lugares/{id}")
    suspend fun updatePlace(@Path("id") id: Int, @Body body: PlaceStatusBody): Response<Unit>

    @GET("admin/categorias")
    suspend fun categories(): AdminCategoryListDto

    @POST("admin/categorias")
    suspend fun createCategory(@Body body: NewCategoryBody): AdminCategoryDto

    @PATCH("admin/categorias/{id}")
    suspend fun updateCategory(@Path("id") id: Int, @Body body: CategoryChangeBody): Response<Unit>

    companion object {
        /** El servidor acepta hasta 100 por página; los datos de la demo caben en una. */
        const val MAX_PAGE = 100
    }
}
