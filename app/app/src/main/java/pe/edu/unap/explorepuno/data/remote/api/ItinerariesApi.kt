package pe.edu.unap.explorepuno.data.remote.api

import pe.edu.unap.explorepuno.data.remote.dto.OrderBody
import pe.edu.unap.explorepuno.data.remote.dto.StopBody
import pe.edu.unap.explorepuno.data.remote.dto.StopUpdateBody
import pe.edu.unap.explorepuno.data.remote.dto.TripBody
import pe.edu.unap.explorepuno.data.remote.dto.TripDto
import pe.edu.unap.explorepuno.data.remote.dto.TripListDto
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
