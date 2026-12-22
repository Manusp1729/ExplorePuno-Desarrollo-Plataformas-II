package pe.edu.unap.explorepuno.core.testing

import kotlinx.coroutines.flow.MutableStateFlow
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.domain.model.CatalogPlace
import pe.edu.unap.explorepuno.domain.model.PlaceReviews
import pe.edu.unap.explorepuno.domain.model.Recommendation
import pe.edu.unap.explorepuno.domain.model.RecommendationRule
import pe.edu.unap.explorepuno.domain.model.Recommendations
import pe.edu.unap.explorepuno.domain.model.Review
import pe.edu.unap.explorepuno.domain.model.ReviewListFilter
import pe.edu.unap.explorepuno.domain.model.ReviewOrder
import pe.edu.unap.explorepuno.domain.model.ReviewResult
import pe.edu.unap.explorepuno.domain.model.RuleDescription
import pe.edu.unap.explorepuno.domain.repository.CommunityRepository

fun review(id: Int, rating: Int, own: Boolean = false, author: String = "Persona $id") =
    Review(id, rating, "Comentario $id", author, own, isEdited = false, isHidden = false, moderationReason = null)

/** Reseñas y favoritos en memoria con las mismas reglas del servidor (una reseña por persona). */
class FakeCommunityRepository(
    val placeReviews: MutableList<Review> = mutableListOf(review(1, 5), review(2, 4)),
    val favoritePlaces: MutableList<CatalogPlace> = mutableListOf(catalogPlace(1), catalogPlace(2)),
    var recs: List<Recommendation> = listOf(
        Recommendation(catalogPlace(3).copy(latitude = -15.72, longitude = -70.16), RecommendationRule.FAVORITE_CATEGORY, "Por Sillustani"),
        Recommendation(catalogPlace(4).copy(latitude = -15.84, longitude = -70.03), RecommendationRule.POPULAR, "Bien calificado"),
    ),
) : CommunityRepository {
    var failNext: ApiException? = null
    val created = mutableListOf<Triple<Int, Int, String>>()

    override val favoriteIds = MutableStateFlow(favoritePlaces.map { it.id }.toSet())

    private fun <T> result(block: () -> T): Result<T> {
        failNext?.let { failNext = null; return Result.failure(it) }
        return runCatching(block)
    }

    private fun summary(): Pair<Double?, Int> {
        val visible = placeReviews.filterNot { it.isHidden }
        return (if (visible.isEmpty()) null else visible.map { it.rating }.average()) to visible.size
    }

    val filters = mutableListOf<ReviewListFilter>()

    override suspend fun reviews(placeId: Int, page: Int, filter: ReviewListFilter) = result {
        filters += filter
        val (avg, count) = summary()
        val matching = placeReviews.filter { filter.stars == null || it.rating == filter.stars }
        val shown = when (filter.order) {
            ReviewOrder.RECENT -> matching
            ReviewOrder.BEST -> matching.sortedByDescending { it.rating }
            ReviewOrder.WORST -> matching.sortedBy { it.rating }
        }
        PlaceReviews(shown, page, shown.size, avg, count, placeReviews.firstOrNull { it.isOwn })
    }

    override suspend fun createReview(placeId: Int, rating: Int, comment: String) = result {
        if (placeReviews.any { it.isOwn }) throw ApiException.Http(409, "RESENA_REPETIDA", "Ya calificaste este lugar. Puedes editar tu reseña.")
        created += Triple(placeId, rating, comment)
        val mine = review(100, rating, own = true).copy(comment = comment.trim())
        placeReviews.add(0, mine)
        val (avg, count) = summary()
        ReviewResult(mine, avg, count)
    }

    override suspend fun updateReview(reviewId: Int, rating: Int, comment: String) = result {
        val index = placeReviews.indexOfFirst { it.id == reviewId && it.isOwn }
        if (index < 0) throw ApiException.Http(403, "PROHIBIDO", "Solo puedes cambiar tus propias reseñas")
        placeReviews[index] = placeReviews[index].copy(rating = rating, comment = comment)
        val (avg, count) = summary()
        ReviewResult(placeReviews[index], avg, count)
    }

    override suspend fun deleteReview(reviewId: Int) = result { placeReviews.removeAll { it.id == reviewId && it.isOwn }; Unit }

    private var accountId: Int? = null
    override fun useAccount(userId: Int?) {
        if (userId != accountId) favoriteIds.value = emptySet()
        accountId = userId
    }

    override suspend fun favorites() = result { favoritePlaces.toList() }.onSuccess { list -> favoriteIds.value = list.map { it.id }.toSet() }

    override suspend fun setFavorite(placeId: Int, favorite: Boolean) = result {
        if (favorite) {
            if (favoritePlaces.none { it.id == placeId }) favoritePlaces.add(0, catalogPlace(placeId))
        } else {
            favoritePlaces.removeAll { it.id == placeId }
        }
        favoriteIds.value = favoritePlaces.map { it.id }.toSet()
    }

    override suspend fun recommendations(size: Int) = result {
        Recommendations(recs, listOf(RuleDescription(RecommendationRule.NEARBY, "La app ordena por cercanía en el teléfono.")))
    }
}
