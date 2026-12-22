package pe.edu.unap.explorepuno.domain.model

// Reseñas, favoritos y recomendaciones de I4, tal como llegan del servidor.

data class Review(
    val id: Int,
    val rating: Int,
    val comment: String,
    val author: String,
    val isOwn: Boolean,
    val isEdited: Boolean,
    /** true si el administrador la ocultó; solo se sabe de la reseña propia. */
    val isHidden: Boolean,
    val moderationReason: String?,
    /** true si esta persona ya la reportó; el servidor solo lo dice de reseñas ajenas y con sesión. */
    val isReported: Boolean = false,
)

/** Motivos que acepta `POST /resenas/{id}/reportes`. [code] es el valor que viaja al servidor. */
enum class ReportReason(val code: String, val label: String) {
    OFFENSIVE("OFENSIVA", "Es ofensiva o agresiva"),
    SPAM("SPAM", "Es publicidad o spam"),
    OFF_TOPIC("FUERA_DE_TEMA", "No habla de este lugar"),
    FAKE("FALSA", "Parece falsa"),
    OTHER("OTRO", "Otro motivo"),
}

data class PlaceReviews(
    val reviews: List<Review>,
    val page: Int,
    val total: Int,
    val average: Double?,
    val count: Int,
    val mine: Review?,
) {
    val hasMore: Boolean get() = page * PAGE_SIZE < total

    companion object {
        const val PAGE_SIZE = 10
    }
}

data class ReviewResult(val review: Review, val average: Double?, val count: Int)

enum class RecommendationRule(val label: String) {
    FAVORITE_CATEGORY("Por tus favoritos"),
    POPULAR("Popular"),
    CATALOG("Del catálogo"),
    NEARBY("Cerca de ti"),
    ;

    companion object {
        fun from(value: String?): RecommendationRule? = when (value) {
            "CATEGORIA_FAVORITA" -> FAVORITE_CATEGORY
            "POPULAR" -> POPULAR
            "CATALOGO" -> CATALOG
            "CERCANIA" -> NEARBY
            else -> null
        }
    }
}

data class Recommendation(val place: CatalogPlace, val rule: RecommendationRule, val reason: String)

data class RuleDescription(val rule: RecommendationRule, val description: String)

data class Recommendations(val items: List<Recommendation>, val rules: List<RuleDescription>)
