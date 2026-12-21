package pe.edu.unap.explorepuno.domain.model

// Catálogo de I2: atractivos y negocios que vienen del backend (tabla lugares).
// Se llaman "CatalogPlace" para no chocar con Place, que es el modelo heredado de RoamReady.

enum class PlaceType(val label: String) {
    ATRACTIVO("Atractivo"),
    NEGOCIO("Negocio");

    companion object {
        fun from(value: String?): PlaceType? = entries.firstOrNull { it.name == value }
    }
}

data class CatalogCategory(val id: Int, val name: String, val slug: String)

data class PlaceImage(val url: String, val description: String, val credit: String?)

/** Tarjeta de Explorar. */
data class CatalogPlace(
    val id: Int,
    val type: PlaceType,
    val name: String,
    val category: CatalogCategory?,
    val district: String?,
    val latitude: Double?,
    val longitude: Double?,
    val mainImageUrl: String?,
    /** Promedio de 1 a 5 (lo calcula I4); null si todavía no hay reseñas. */
    val rating: Double?,
    val reviewCount: Int,
    val isDemo: Boolean,
)

/** Ficha completa (RF-05). */
data class CatalogPlaceDetail(
    val summary: CatalogPlace,
    val description: String,
    val recommendations: String?,
    val address: String?,
    val schedule: String?,
    val phone: String?,
    val website: String?,
    val referencePrice: String?,
    val source: String?,
    val images: List<PlaceImage>,
)

/** Una página de GET /lugares. */
data class CatalogPage(
    val places: List<CatalogPlace>,
    val page: Int,
    val total: Int,
) {
    val hasMore: Boolean get() = page * PAGE_SIZE < total

    companion object {
        const val PAGE_SIZE = 20
    }
}

data class CatalogFilter(
    val query: String = "",
    val type: PlaceType? = null,
    /** Slug de la categoría, por ejemplo "arqueologia". */
    val categorySlug: String? = null,
)

enum class ChangeRequestStatus(val label: String) {
    PENDIENTE("Pendiente de revisión"),
    APROBADA("Aprobada"),
    RECHAZADA("Rechazada");

    companion object {
        fun from(value: String?): ChangeRequestStatus = entries.firstOrNull { it.name == value } ?: PENDIENTE
    }
}

data class ChangeRequest(
    val id: Int,
    /** Campos pedidos, ya con su nombre en español: "Teléfono" → "951 000 111". */
    val changes: Map<String, String>,
    val status: ChangeRequestStatus,
    val rejectionReason: String?,
    val createdAt: String?,
)

/** Negocio asignado al responsable, con lo que hoy muestra la ficha y sus solicitudes. */
data class Business(
    val detail: CatalogPlaceDetail,
    /** PUBLICADO, BORRADOR u OCULTO. */
    val status: String,
    val requests: List<ChangeRequest>,
) {
    val hasPendingRequest: Boolean get() = requests.any { it.status == ChangeRequestStatus.PENDIENTE }
}

/** Lo que el responsable quiere cambiar. Un campo null no se envía. */
data class ChangeRequestDraft(
    val phone: String? = null,
    val schedule: String? = null,
    val website: String? = null,
    val description: String? = null,
) {
    val isEmpty: Boolean get() = listOf(phone, schedule, website, description).all { it == null }
}
