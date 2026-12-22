package pe.edu.unap.explorepuno.domain.model

import java.time.Instant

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
    /** Cuándo se publicó; null si el servidor no lo envía. */
    val createdAt: Instant? = null,
)

data class PlaceReviews(
    val reviews: List<Review>,
    val page: Int,
    val total: Int,
    val average: Double?,
    val count: Int,
    val mine: Review?,
    /** Reseñas visibles por calificación (1 a 5); vacío si el servidor no lo envía. */
    val distribution: Map<Int, Int> = emptyMap(),
) {
    val hasMore: Boolean get() = page * PAGE_SIZE < total

    companion object {
        const val PAGE_SIZE = 10
    }
}

enum class ReviewOrder(val label: String, val apiValue: String) {
    RECENT("Recientes", "recientes"),
    BEST("Mejores", "mejores"),
    WORST("Peores", "peores"),
}

/** Cómo se listan las reseñas; [stars] null muestra todas. */
data class ReviewListFilter(val order: ReviewOrder = ReviewOrder.RECENT, val stars: Int? = null)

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
