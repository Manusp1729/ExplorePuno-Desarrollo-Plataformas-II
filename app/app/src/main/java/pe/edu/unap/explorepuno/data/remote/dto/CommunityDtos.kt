package pe.edu.unap.explorepuno.data.remote.dto

import com.google.gson.annotations.SerializedName
import retrofit2.http.PATCH

// Forma exacta del JSON de reseñas, favoritos y recomendaciones (I4). Los repositorios los convierten a modelos de domain.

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
)

data class ReviewPageDto(
    @SerializedName("datos") val data: List<ReviewDto>?,
    @SerializedName("pagina") val page: Int?,
    @SerializedName("total") val total: Int?,
    @SerializedName("promedio") val average: Double?,
    @SerializedName("totalResenas") val count: Int?,
    @SerializedName("distribucion") val distribution: Map<String, Int>?,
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
