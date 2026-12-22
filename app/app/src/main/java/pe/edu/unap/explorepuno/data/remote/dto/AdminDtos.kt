package pe.edu.unap.explorepuno.data.remote.dto

import com.google.gson.annotations.SerializedName
import retrofit2.http.PATCH

// Forma exacta del JSON de administración (módulo 8). Los repositorios los convierten a modelos de domain.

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
