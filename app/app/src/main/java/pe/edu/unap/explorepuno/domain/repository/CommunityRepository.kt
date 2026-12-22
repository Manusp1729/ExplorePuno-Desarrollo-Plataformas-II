package pe.edu.unap.explorepuno.domain.repository

import kotlinx.coroutines.flow.StateFlow
import pe.edu.unap.explorepuno.domain.model.CatalogPlace
import pe.edu.unap.explorepuno.domain.model.PlaceReviews
import pe.edu.unap.explorepuno.domain.model.Recommendations
import pe.edu.unap.explorepuno.domain.model.ReviewListFilter
import pe.edu.unap.explorepuno.domain.model.ReviewResult

/** Reseñas (RF-10, RF-11), favoritos (RF-09) y recomendaciones (RF-12) contra el backend de I4. */
interface CommunityRepository {
    suspend fun reviews(placeId: Int, page: Int = 1, filter: ReviewListFilter = ReviewListFilter()): Result<PlaceReviews>
    suspend fun createReview(placeId: Int, rating: Int, comment: String): Result<ReviewResult>
    suspend fun updateReview(reviewId: Int, rating: Int, comment: String): Result<ReviewResult>
    suspend fun deleteReview(reviewId: Int): Result<Unit>

    /** Ids de los favoritos conocidos, para pintar la estrella en la ficha sin otra consulta. */
    val favoriteIds: StateFlow<Set<Int>>
    /** Indica de quién es la sesión (null sin sesión). Al cambiar de cuenta se olvidan los ids de la anterior. */
    fun useAccount(userId: Int?)
    suspend fun favorites(): Result<List<CatalogPlace>>
    suspend fun setFavorite(placeId: Int, favorite: Boolean): Result<Unit>

    suspend fun recommendations(size: Int = 10): Result<Recommendations>
}
