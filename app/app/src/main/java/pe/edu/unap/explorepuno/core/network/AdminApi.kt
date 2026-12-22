package pe.edu.unap.explorepuno.core.network

import com.google.gson.annotations.SerializedName
import pe.edu.unap.explorepuno.data.catalog.remote.CatalogCategoryDto
import pe.edu.unap.explorepuno.data.catalog.remote.ChangeRequestDto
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

data class AdminUserDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("nombre") val name: String?,
    @SerializedName("correo") val email: String?,
    @SerializedName("rol") val role: String?,
    @SerializedName("activo") val active: Boolean?,
)

data class AdminUserPageDto(@SerializedName("datos") val data: List<AdminUserDto>?)

/** En PATCH Gson omite los null: solo viaja lo que cambia. */
data class UserChangeBody(
    @SerializedName("rol") val role: String? = null,
    @SerializedName("activo") val active: Boolean? = null,
)

data class TemporaryPasswordDto(@SerializedName("claveTemporal") val password: String?)

data class AdminReviewDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("lugarNombre") val placeName: String?,
    @SerializedName("autor") val author: String?,
    @SerializedName("calificacion") val rating: Int?,
    @SerializedName("comentario") val comment: String?,
    @SerializedName("estado") val status: String?,
    @SerializedName("motivoModeracion") val moderationReason: String?,
)

data class AdminReviewPageDto(@SerializedName("datos") val data: List<AdminReviewDto>?)

data class ModerationBody(
    @SerializedName("estado") val status: String,
    @SerializedName("motivo") val reason: String? = null,
)

data class ChangeRequestPageDto(@SerializedName("datos") val data: List<ChangeRequestDto>?)

data class RequestDecisionBody(
    @SerializedName("decision") val decision: String,
    @SerializedName("motivo") val reason: String? = null,
)

data class AdminPlaceDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("nombre") val name: String?,
    @SerializedName("tipo") val type: String?,
    @SerializedName("categoria") val category: CatalogCategoryDto?,
    @SerializedName("estado") val status: String?,
    @SerializedName("esDemo") val isDemo: Boolean?,
)

data class AdminPlacePageDto(@SerializedName("datos") val data: List<AdminPlaceDto>?)

data class PlaceStatusBody(@SerializedName("estado") val status: String)

data class AdminCategoryDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("nombre") val name: String?,
    @SerializedName("tipo") val type: String?,
    @SerializedName("activa") val active: Boolean?,
)

data class AdminCategoryListDto(@SerializedName("datos") val data: List<AdminCategoryDto>?)

data class NewCategoryBody(
    @SerializedName("nombre") val name: String,
    @SerializedName("tipo") val type: String,
)

data class CategoryChangeBody(@SerializedName("activa") val active: Boolean)
