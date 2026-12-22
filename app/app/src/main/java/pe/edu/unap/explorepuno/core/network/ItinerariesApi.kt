package pe.edu.unap.explorepuno.core.network

import com.google.gson.annotations.SerializedName
import pe.edu.unap.explorepuno.data.catalog.remote.PlaceDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/** Rutas de itinerarios de I3 (Jonathan). Todas exigen sesión; un itinerario ajeno responde 404. */
interface ItinerariesApi {
    @GET("itinerarios")
    suspend fun list(): TripListDto

    @POST("itinerarios")
    suspend fun create(@Body body: TripBody): TripDto

    @GET("itinerarios/{id}")
    suspend fun get(@Path("id") id: Int): TripDto

    @PATCH("itinerarios/{id}")
    suspend fun update(@Path("id") id: Int, @Body body: TripBody): TripDto

    @DELETE("itinerarios/{id}")
    suspend fun delete(@Path("id") id: Int): Response<Unit>

    @POST("itinerarios/{id}/paradas")
    suspend fun addStop(@Path("id") id: Int, @Body body: StopBody): TripDto

    @PUT("itinerarios/{id}/orden")
    suspend fun reorder(@Path("id") id: Int, @Body body: OrderBody): TripDto

    @PATCH("itinerarios/{id}/paradas/{stopId}")
    suspend fun updateStop(@Path("id") id: Int, @Path("stopId") stopId: Int, @Body body: StopUpdateBody): TripDto

    @DELETE("itinerarios/{id}/paradas/{stopId}")
    suspend fun removeStop(@Path("id") id: Int, @Path("stopId") stopId: Int): TripDto
}

data class TripListDto(@SerializedName("datos") val data: List<TripDto>?)

data class TripDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("nombre") val name: String?,
    @SerializedName("fecha") val date: String?,
    @SerializedName("notas") val notes: String?,
    @SerializedName("totalParadas") val stopCount: Int?,
    @SerializedName("paradas") val stops: List<StopDto>?,
    @SerializedName("totalVisitadas") val visitedCount: Int? = null,
    @SerializedName("portada") val coverUrl: String? = null,
)

data class StopDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("orden") val order: Int?,
    @SerializedName("nota") val note: String?,
    @SerializedName("visitado") val visited: Boolean?,
    @SerializedName("publicado") val published: Boolean?,
    @SerializedName("lugar") val place: PlaceDto?,
)

/** Gson omite los null: en PATCH solo viaja lo que cambia. */
data class TripBody(
    @SerializedName("nombre") val name: String? = null,
    @SerializedName("fecha") val date: String? = null,
    @SerializedName("notas") val notes: String? = null,
)

data class StopBody(
    @SerializedName("lugarId") val placeId: Int,
    @SerializedName("nota") val note: String? = null,
)

data class OrderBody(@SerializedName("paradas") val stopIds: List<Int>)

data class StopUpdateBody(
    @SerializedName("visitado") val visited: Boolean? = null,
    /** Una nota vacía borra la que había. */
    @SerializedName("nota") val note: String? = null,
)
