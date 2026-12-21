package pe.edu.unap.explorepuno.domain.repository

import pe.edu.unap.explorepuno.domain.model.Business
import pe.edu.unap.explorepuno.domain.model.CatalogFilter
import pe.edu.unap.explorepuno.domain.model.CatalogPage
import pe.edu.unap.explorepuno.domain.model.CatalogPlace
import pe.edu.unap.explorepuno.domain.model.CatalogPlaceDetail
import pe.edu.unap.explorepuno.domain.model.ChangeRequest
import pe.edu.unap.explorepuno.domain.model.ChangeRequestDraft

/**
 * Catálogo de I2. Los datos viven en el servidor: cada llamada va a la API y devuelve [Result]
 * con un mensaje en español si falla (sin red, 404, 403, 409...).
 */
interface CatalogRepository {
    suspend fun searchPlaces(filter: CatalogFilter, page: Int = 1): Result<CatalogPage>
    suspend fun getPlace(id: Int): Result<CatalogPlaceDetail>

    /** Todos los lugares publicados, para el mapa de I3 (se piden en páginas de 100). */
    suspend fun allPlaces(): Result<List<CatalogPlace>>
    suspend fun getMyBusinesses(): Result<List<Business>>
    suspend fun sendChangeRequest(businessId: Int, draft: ChangeRequestDraft): Result<ChangeRequest>
}
