package pe.edu.unap.explorepuno.core.testing

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.domain.model.Business
import pe.edu.unap.explorepuno.domain.model.CatalogFilter
import pe.edu.unap.explorepuno.domain.model.CatalogPage
import pe.edu.unap.explorepuno.domain.model.CatalogPlace
import pe.edu.unap.explorepuno.domain.model.CatalogPlaceDetail
import pe.edu.unap.explorepuno.domain.model.Category
import pe.edu.unap.explorepuno.domain.model.CategoryType
import pe.edu.unap.explorepuno.domain.model.ChangeRequest
import pe.edu.unap.explorepuno.domain.model.ChangeRequestDraft
import pe.edu.unap.explorepuno.domain.model.ChangeRequestStatus
import pe.edu.unap.explorepuno.domain.model.PlaceType
import pe.edu.unap.explorepuno.domain.repository.CatalogRepository
import pe.edu.unap.explorepuno.domain.repository.CategoryRepository

fun catalogPlace(id: Int, type: PlaceType = PlaceType.ATRACTIVO, name: String = "Lugar $id") = CatalogPlace(
    id = id,
    type = type,
    name = name,
    category = null,
    district = "Puno",
    latitude = -15.84,
    longitude = -70.02,
    mainImageUrl = null,
    rating = null,
    reviewCount = 0,
    isDemo = true,
)

fun placeDetail(id: Int, phone: String? = "951000111") = CatalogPlaceDetail(
    summary = catalogPlace(id, PlaceType.NEGOCIO),
    description = "Restaurante de comida típica frente al lago Titicaca.",
    recommendations = null,
    address = null,
    schedule = "Lun a Sab 9:00-18:00",
    phone = phone,
    website = null,
    referencePrice = null,
    source = null,
    images = emptyList(),
)

/** Catálogo en memoria: [places] se reparte en páginas de 20 como el backend. */
class FakeCatalogRepository(
    var places: List<CatalogPlace> = (1..25).map { catalogPlace(it) },
) : CatalogRepository {
    var failNext: ApiException? = null
    val searches = mutableListOf<Pair<CatalogFilter, Int>>()
    var businesses: List<Business> = emptyList()
    val sentDrafts = mutableListOf<Pair<Int, ChangeRequestDraft>>()
    var sendError: ApiException? = null

    private fun <T> failOr(block: () -> T): Result<T> {
        val error = failNext
        failNext = null
        return if (error != null) Result.failure(error) else Result.success(block())
    }

    override suspend fun searchPlaces(filter: CatalogFilter, page: Int): Result<CatalogPage> = failOr {
        searches += filter to page
        val filtered = places.filter { filter.type == null || it.type == filter.type }
            .filter { filter.query.isBlank() || it.name.contains(filter.query, ignoreCase = true) }
        val from = (page - 1) * CatalogPage.PAGE_SIZE
        CatalogPage(filtered.drop(from).take(CatalogPage.PAGE_SIZE), page, filtered.size)
    }

    override suspend fun getPlace(id: Int): Result<CatalogPlaceDetail> = failOr { placeDetail(id) }

    override suspend fun allPlaces(): Result<List<CatalogPlace>> = failOr { places }

    override suspend fun getMyBusinesses(): Result<List<Business>> = failOr { businesses }

    override suspend fun sendChangeRequest(businessId: Int, draft: ChangeRequestDraft): Result<ChangeRequest> {
        sendError?.let { sendError = null; return Result.failure(it) }
        sentDrafts += businessId to draft
        return Result.success(ChangeRequest(1, mapOf("Teléfono" to (draft.phone ?: "")), ChangeRequestStatus.PENDIENTE, null, null))
    }
}

class FakeCategoryRepository(
    initial: List<Category> = listOf(
        Category(1, "Arqueología", "arqueologia", CategoryType.ATRACTIVO, null),
        Category(2, "Restaurantes", "restaurantes", CategoryType.NEGOCIO, null),
    ),
) : CategoryRepository {
    private val categories = MutableStateFlow(initial)
    override fun observeCategories(): Flow<List<Category>> = categories
    override suspend fun refreshCategories(): Result<Unit> = Result.success(Unit)
}
