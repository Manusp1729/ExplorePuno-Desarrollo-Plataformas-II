package pe.edu.unap.explorepuno.data.repository

import pe.edu.unap.explorepuno.core.common.dispatcher.IoDispatcher
import pe.edu.unap.explorepuno.data.remote.api.CatalogApi
import pe.edu.unap.explorepuno.core.network.apiCall
import pe.edu.unap.explorepuno.data.mapper.toBody
import pe.edu.unap.explorepuno.data.mapper.toBusinessOrNull
import pe.edu.unap.explorepuno.data.mapper.toCatalogDetail
import pe.edu.unap.explorepuno.data.mapper.toDomain
import pe.edu.unap.explorepuno.data.mapper.toDomainOrNull
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.domain.model.Business
import pe.edu.unap.explorepuno.domain.model.CatalogFilter
import pe.edu.unap.explorepuno.domain.model.CatalogPage
import pe.edu.unap.explorepuno.domain.model.CatalogPlace
import pe.edu.unap.explorepuno.domain.model.CatalogPlaceDetail
import pe.edu.unap.explorepuno.domain.model.ChangeRequest
import pe.edu.unap.explorepuno.domain.model.ChangeRequestDraft
import pe.edu.unap.explorepuno.domain.repository.CatalogRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Catálogo de I2 contra el backend. No guarda nada en Room: la ficha pública puede cambiar en
 * cualquier momento (CA-08), así que siempre se muestra lo último que responde el servidor.
 */
class CatalogRepositoryImpl @Inject constructor(
    private val api: CatalogApi,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : CatalogRepository {
    override suspend fun searchPlaces(filter: CatalogFilter, page: Int): Result<CatalogPage> =
        withContext(ioDispatcher) {
            apiCall {
                api.getPlaces(
                    query = filter.query.trim().takeIf { it.isNotEmpty() },
                    type = filter.type?.name,
                    category = filter.categorySlug,
                    page = page,
                    size = CatalogPage.PAGE_SIZE,
                )
            }.map { it.toDomain() }
        }

    override suspend fun getPlace(id: Int): Result<CatalogPlaceDetail> = withContext(ioDispatcher) {
        apiCall { api.getPlace(id).toCatalogDetail() }
    }

    override suspend fun allPlaces(): Result<List<CatalogPlace>> = withContext(ioDispatcher) {
        apiCall {
            val places = mutableListOf<CatalogPlace>()
            var page = 1
            do {
                val response = api.getPlaces(page = page, size = MAP_PAGE_SIZE).toDomain()
                places += response.places
                page += 1
                // Tope de seguridad: el catálogo de la región no llega a 1000 lugares.
            } while (response.page * MAP_PAGE_SIZE < response.total && page <= 10)
            places.distinctBy { it.id }
        }
    }

    override suspend fun getMyBusinesses(): Result<List<Business>> = withContext(ioDispatcher) {
        apiCall { api.getMyBusinesses() }.map { response -> response.data.orEmpty().mapNotNull { it.toBusinessOrNull() } }
    }

    override suspend fun sendChangeRequest(businessId: Int, draft: ChangeRequestDraft): Result<ChangeRequest> =
        withContext(ioDispatcher) {
            apiCall { api.sendChangeRequest(businessId, draft.toBody()) }
                .mapCatching { it.toDomainOrNull() ?: throw ApiException.InvalidResponse() }
        }

    private companion object {
        /** El máximo que acepta el backend por página. */
        const val MAP_PAGE_SIZE = 100
    }
}
