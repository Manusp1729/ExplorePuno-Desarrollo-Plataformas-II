package pe.edu.unap.explorepuno.data.remote.api

import pe.edu.unap.explorepuno.data.remote.dto.FavoriteListDto
import pe.edu.unap.explorepuno.data.remote.dto.RecommendationListDto
import pe.edu.unap.explorepuno.data.remote.dto.ReviewBody
import pe.edu.unap.explorepuno.data.remote.dto.ReviewPageDto
import pe.edu.unap.explorepuno.data.remote.dto.ReviewResultDto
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
    suspend fun reviews(
        @Path("id") placeId: Int,
        @Query("pagina") page: Int,
        @Query("tamano") size: Int,
        @Query("orden") order: String,
        @Query("calificacion") stars: Int?,
    ): ReviewPageDto

    @POST("lugares/{id}/resenas")
    suspend fun createReview(@Path("id") placeId: Int, @Body body: ReviewBody): ReviewResultDto

    @PATCH("resenas/{id}")
    suspend fun updateReview(@Path("id") reviewId: Int, @Body body: ReviewBody): ReviewResultDto

    @DELETE("resenas/{id}")
    suspend fun deleteReview(@Path("id") reviewId: Int): Response<Unit>

    @GET("favoritos")
    suspend fun favorites(): FavoriteListDto

    @PUT("favoritos/{id}")
    suspend fun addFavorite(@Path("id") placeId: Int): Response<Unit>

    @DELETE("favoritos/{id}")
    suspend fun removeFavorite(@Path("id") placeId: Int): Response<Unit>

    @GET("recomendaciones")
    suspend fun recommendations(@Query("tamano") size: Int): RecommendationListDto
}
