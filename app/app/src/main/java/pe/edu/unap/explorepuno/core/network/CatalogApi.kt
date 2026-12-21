package pe.edu.unap.explorepuno.core.network

import pe.edu.unap.explorepuno.data.catalog.remote.BusinessListDto
import pe.edu.unap.explorepuno.data.catalog.remote.ChangeRequestBody
import pe.edu.unap.explorepuno.data.catalog.remote.ChangeRequestDto
import pe.edu.unap.explorepuno.data.catalog.remote.PlaceDto
import pe.edu.unap.explorepuno.data.catalog.remote.PlacePageDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Rutas del catálogo de I2 (Manuel). Contrato en backend/docs/openapi.yaml. */
interface CatalogApi {
    /** Explorar: búsqueda, filtros y páginas de 20 (RF-02, RF-03, RF-04, RNF-03). Sin sesión. */
    @GET("lugares")
    suspend fun getPlaces(
        @Query("q") query: String? = null,
        @Query("tipo") type: String? = null,
        @Query("categoria") category: String? = null,
        @Query("pagina") page: Int = 1,
        @Query("tamano") size: Int = PAGE_SIZE,
    ): PlacePageDto

    /** Ficha del lugar. Un lugar oculto o inexistente responde 404. */
    @GET("lugares/{id}")
    suspend fun getPlace(@Path("id") id: Int): PlaceDto

    /** Negocios asignados al responsable, con sus solicitudes recientes (RF-13). */
    @GET("negocios/mios")
    suspend fun getMyBusinesses(): BusinessListDto

    /** Pide un cambio; el administrador lo aprueba. 409 si ya hay una pendiente. */
    @POST("negocios/{id}/solicitudes")
    suspend fun sendChangeRequest(@Path("id") businessId: Int, @Body body: ChangeRequestBody): ChangeRequestDto

    companion object {
        const val PAGE_SIZE = 20
    }
}
