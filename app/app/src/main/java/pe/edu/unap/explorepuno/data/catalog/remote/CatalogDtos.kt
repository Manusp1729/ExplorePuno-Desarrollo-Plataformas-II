package pe.edu.unap.explorepuno.data.catalog.remote

import com.google.gson.annotations.SerializedName

// Respuestas del catálogo de I2 (backend/src/utils/lugares.js y routes/negocios.js).
// Todo es nullable: si el servidor omite un campo, el mapper decide qué hacer y la app no se cierra.

data class CatalogCategoryDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("nombre") val name: String?,
    @SerializedName("slug") val slug: String?,
)

data class PlaceImageDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("url") val url: String?,
    @SerializedName("descripcion") val description: String?,
    @SerializedName("credito") val credit: String?,
)

/** Tarjeta de Explorar (GET /lugares) y también la base de la ficha y de Mis negocios. */
data class PlaceDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("tipo") val type: String?,
    @SerializedName("nombre") val name: String?,
    @SerializedName("categoria") val category: CatalogCategoryDto?,
    @SerializedName("distrito") val district: String?,
    @SerializedName("latitud") val latitude: Double?,
    @SerializedName("longitud") val longitude: Double?,
    @SerializedName("imagenPrincipal") val mainImage: String?,
    @SerializedName("promedio") val rating: Double?,
    @SerializedName("totalResenas") val reviewCount: Int?,
    @SerializedName("esDemo") val isDemo: Boolean?,
    // Solo en la ficha (GET /lugares/{id}) y en Mis negocios:
    @SerializedName("descripcion") val description: String? = null,
    @SerializedName("recomendaciones") val recommendations: String? = null,
    @SerializedName("direccion") val address: String? = null,
    @SerializedName("horario") val schedule: String? = null,
    @SerializedName("telefono") val phone: String? = null,
    @SerializedName("sitioWeb") val website: String? = null,
    @SerializedName("precioReferencial") val referencePrice: String? = null,
    @SerializedName("fuente") val source: String? = null,
    @SerializedName("imagenes") val images: List<PlaceImageDto>? = null,
    @SerializedName("actualizadoEn") val updatedAt: String? = null,
    // Solo en Mis negocios:
    @SerializedName("estado") val status: String? = null,
    @SerializedName("solicitudes") val requests: List<ChangeRequestDto>? = null,
)

data class PlacePageDto(
    @SerializedName("datos") val data: List<PlaceDto>?,
    @SerializedName("pagina") val page: Int?,
    @SerializedName("tamano") val size: Int?,
    @SerializedName("total") val total: Int?,
)

data class BusinessListDto(@SerializedName("datos") val data: List<PlaceDto>?)

data class ChangeRequestDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("lugarId") val placeId: Int?,
    @SerializedName("lugarNombre") val placeName: String?,
    /** Solo en GET /admin/solicitudes: quién pidió el cambio. */
    @SerializedName("usuarioNombre") val requesterName: String? = null,
    @SerializedName("cambios") val changes: Map<String, Any?>?,
    @SerializedName("estado") val status: String?,
    @SerializedName("motivoRechazo") val rejectionReason: String?,
    @SerializedName("creadoEn") val createdAt: String?,
    @SerializedName("revisadoEn") val reviewedAt: String?,
)

/** Cuerpo de POST /negocios/{id}/solicitudes. Gson omite los campos null: solo viaja lo que cambia. */
data class ChangeRequestBody(
    @SerializedName("telefono") val phone: String? = null,
    @SerializedName("horario") val schedule: String? = null,
    @SerializedName("sitioWeb") val website: String? = null,
    @SerializedName("descripcion") val description: String? = null,
)
