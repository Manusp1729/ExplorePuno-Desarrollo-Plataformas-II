package pe.edu.unap.explorepuno.core.network

import com.google.gson.annotations.SerializedName
import pe.edu.unap.explorepuno.data.catalog.remote.PlaceDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Rutas de I4 (Alain): reseñas, favoritos y recomendaciones. */
interface CommunityApi {
    @GET("lugares/{id}/resenas")
    suspend fun reviews(@Path("id") placeId: Int, @Query("pagina") page: Int, @Query("tamano") size: Int): ReviewPageDto

    @POST("lugares/{id}/resenas")
    suspend fun createReview(@Path("id") placeId: Int, @Body body: ReviewBody): ReviewResultDto

    @PATCH("resenas/{id}")
    suspend fun updateReview(@Path("id") reviewId: Int, @Body body: ReviewBody): ReviewResultDto

    @DELETE("resenas/{id}")
    suspend fun deleteReview(@Path("id") reviewId: Int): Response<Unit>

    @POST("resenas/{id}/reportes")
    suspend fun reportReview(@Path("id") reviewId: Int, @Body body: ReportBody): Response<Unit>

    @GET("favoritos")
    suspend fun favorites(): FavoriteListDto

    @PUT("favoritos/{id}")
    suspend fun addFavorite(@Path("id") placeId: Int): Response<Unit>

    @DELETE("favoritos/{id}")
    suspend fun removeFavorite(@Path("id") placeId: Int): Response<Unit>

    @GET("recomendaciones")
    suspend fun recommendations(@Query("tamano") size: Int): RecommendationListDto
}

data class ReviewDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("calificacion") val rating: Int?,
    @SerializedName("comentario") val comment: String?,
    @SerializedName("autor") val author: String?,
    @SerializedName("propia") val own: Boolean?,
    @SerializedName("editada") val edited: Boolean?,
    @SerializedName("estado") val status: String?,
    @SerializedName("motivoModeracion") val moderationReason: String?,
    @SerializedName("creadoEn") val createdAt: String?,
    @SerializedName("reportada") val reported: Boolean?,
)

data class ReviewPageDto(
    @SerializedName("datos") val data: List<ReviewDto>?,
    @SerializedName("pagina") val page: Int?,
    @SerializedName("total") val total: Int?,
    @SerializedName("promedio") val average: Double?,
    @SerializedName("totalResenas") val count: Int?,
    @SerializedName("miResena") val mine: ReviewDto?,
)

data class ReviewResultDto(
    @SerializedName("resena") val review: ReviewDto?,
    @SerializedName("promedio") val average: Double?,
    @SerializedName("totalResenas") val count: Int?,
)

/** En PATCH Gson omite los null: solo viaja lo que cambia. */
data class ReviewBody(
    @SerializedName("calificacion") val rating: Int? = null,
    @SerializedName("comentario") val comment: String? = null,
)

data class ReportBody(
    @SerializedName("motivo") val reason: String,
    @SerializedName("detalle") val detail: String? = null,
)

data class FavoriteListDto(@SerializedName("datos") val data: List<PlaceDto>?)

data class RecommendationDto(
    @SerializedName("lugar") val place: PlaceDto?,
    @SerializedName("regla") val rule: String?,
    @SerializedName("motivo") val reason: String?,
)

data class RuleDto(
    @SerializedName("regla") val rule: String?,
    @SerializedName("descripcion") val description: String?,
)

data class RecommendationListDto(
    @SerializedName("datos") val data: List<RecommendationDto>?,
    @SerializedName("reglas") val rules: List<RuleDto>?,
)
