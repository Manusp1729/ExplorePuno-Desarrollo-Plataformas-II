package pe.edu.unap.explorepuno.data.repository

import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import pe.edu.unap.explorepuno.core.common.dispatcher.IoDispatcher
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.data.remote.api.CommunityApi
import pe.edu.unap.explorepuno.data.remote.dto.ReviewBody
import pe.edu.unap.explorepuno.data.remote.dto.ReviewDto
import pe.edu.unap.explorepuno.data.remote.dto.ReviewResultDto
import pe.edu.unap.explorepuno.core.network.apiCall
import pe.edu.unap.explorepuno.data.mapper.toCatalogPlaceOrNull
import pe.edu.unap.explorepuno.domain.model.CatalogPlace
import pe.edu.unap.explorepuno.domain.model.PlaceReviews
import pe.edu.unap.explorepuno.domain.model.Recommendation
import pe.edu.unap.explorepuno.domain.model.RecommendationRule
import pe.edu.unap.explorepuno.domain.model.Recommendations
import pe.edu.unap.explorepuno.domain.model.Review
import pe.edu.unap.explorepuno.domain.model.ReviewListFilter
import pe.edu.unap.explorepuno.domain.model.ReviewResult
import pe.edu.unap.explorepuno.domain.model.RuleDescription
import pe.edu.unap.explorepuno.domain.repository.CommunityRepository
import retrofit2.HttpException
import retrofit2.Response

/**
 * Todo vive en el servidor: un favorito sigue ahí al reiniciar la app o cambiar de teléfono (CA-05).
 * [favoriteIds] es solo un reflejo en memoria de la última lista leída o del último cambio.
 */
@Singleton
class CommunityRepositoryImpl @Inject constructor(
    private val api: CommunityApi,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : CommunityRepository {
    private val _favoriteIds = MutableStateFlow<Set<Int>>(emptySet())
    override val favoriteIds: StateFlow<Set<Int>> = _favoriteIds.asStateFlow()

    @Volatile private var accountId: Int? = null

    override fun useAccount(userId: Int?) {
        if (userId == accountId) return
        accountId = userId
        _favoriteIds.value = emptySet()
    }

    override suspend fun reviews(placeId: Int, page: Int, filter: ReviewListFilter): Result<PlaceReviews> = withContext(ioDispatcher) {
        apiCall {
            val dto = api.reviews(placeId, page, PlaceReviews.PAGE_SIZE, filter.order.apiValue, filter.stars)
            PlaceReviews(
                reviews = dto.data.orEmpty().mapNotNull { it.toDomainOrNull() },
                page = dto.page ?: page,
                total = dto.total ?: 0,
                average = dto.average,
                count = dto.count ?: 0,
                mine = dto.mine?.toDomainOrNull(),
                distribution = dto.distribution.orEmpty()
                    .mapNotNull { (stars, n) -> stars.toIntOrNull()?.takeIf { it in 1..5 }?.let { it to n } }
                    .toMap(),
            )
        }
    }

    override suspend fun createReview(placeId: Int, rating: Int, comment: String) = withContext(ioDispatcher) {
        apiCall { api.createReview(placeId, ReviewBody(rating, comment.trim())).toDomain() }
    }

    override suspend fun updateReview(reviewId: Int, rating: Int, comment: String) = withContext(ioDispatcher) {
        apiCall { api.updateReview(reviewId, ReviewBody(rating, comment.trim())).toDomain() }
    }

    override suspend fun deleteReview(reviewId: Int): Result<Unit> = withContext(ioDispatcher) {
        apiCall { api.deleteReview(reviewId).orThrow() }
    }

    override suspend fun favorites(): Result<List<CatalogPlace>> = withContext(ioDispatcher) {
        apiCall { api.favorites().data.orEmpty().mapNotNull { it.toCatalogPlaceOrNull() } }
            .onSuccess { places -> _favoriteIds.value = places.map { it.id }.toSet() }
    }

    override suspend fun setFavorite(placeId: Int, favorite: Boolean): Result<Unit> = withContext(ioDispatcher) {
        apiCall { (if (favorite) api.addFavorite(placeId) else api.removeFavorite(placeId)).orThrow() }
            .onSuccess { _favoriteIds.update { if (favorite) it + placeId else it - placeId } }
    }

    override suspend fun recommendations(size: Int): Result<Recommendations> = withContext(ioDispatcher) {
        apiCall {
            val dto = api.recommendations(size)
            Recommendations(
                items = dto.data.orEmpty().mapNotNull { item ->
                    val place = item.place?.toCatalogPlaceOrNull() ?: return@mapNotNull null
                    val rule = RecommendationRule.from(item.rule) ?: return@mapNotNull null
                    Recommendation(place, rule, item.reason.orEmpty())
                },
                rules = dto.rules.orEmpty().mapNotNull { r ->
                    val rule = RecommendationRule.from(r.rule) ?: return@mapNotNull null
                    RuleDescription(rule, r.description.orEmpty())
                },
            )
        }
    }
}

private fun Response<Unit>.orThrow() {
    if (!isSuccessful) throw HttpException(this)
}

fun ReviewDto.toDomainOrNull(): Review? {
    val id = id ?: return null
    val rating = rating?.takeIf { it in 1..5 } ?: return null
    return Review(
        id = id,
        rating = rating,
        comment = comment.orEmpty(),
        author = author?.takeIf { it.isNotBlank() } ?: "Anónimo",
        isOwn = own ?: false,
        isEdited = edited ?: false,
        isHidden = status == "OCULTA",
        moderationReason = moderationReason?.takeIf { it.isNotBlank() },
        createdAt = createdAt?.let { runCatching { Instant.parse(it) }.getOrNull() },
    )
}

private fun ReviewResultDto.toDomain(): ReviewResult =
    ReviewResult(review?.toDomainOrNull() ?: throw ApiException.InvalidResponse(), average, count ?: 0)
