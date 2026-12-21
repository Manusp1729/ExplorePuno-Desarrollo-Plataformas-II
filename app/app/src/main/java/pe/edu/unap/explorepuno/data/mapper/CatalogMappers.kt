package pe.edu.unap.explorepuno.data.mapper

import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.data.catalog.remote.ChangeRequestBody
import pe.edu.unap.explorepuno.data.catalog.remote.ChangeRequestDto
import pe.edu.unap.explorepuno.data.catalog.remote.PlaceDto
import pe.edu.unap.explorepuno.data.catalog.remote.PlacePageDto
import pe.edu.unap.explorepuno.domain.model.Business
import pe.edu.unap.explorepuno.domain.model.CatalogCategory
import pe.edu.unap.explorepuno.domain.model.CatalogPage
import pe.edu.unap.explorepuno.domain.model.CatalogPlace
import pe.edu.unap.explorepuno.domain.model.CatalogPlaceDetail
import pe.edu.unap.explorepuno.domain.model.ChangeRequest
import pe.edu.unap.explorepuno.domain.model.ChangeRequestDraft
import pe.edu.unap.explorepuno.domain.model.ChangeRequestStatus
import pe.edu.unap.explorepuno.domain.model.PlaceImage
import pe.edu.unap.explorepuno.domain.model.PlaceType

/** Un lugar sin id, tipo o nombre no se puede mostrar: se descarta en vez de cerrar la app. */
fun PlaceDto.toCatalogPlaceOrNull(): CatalogPlace? {
    val id = id ?: return null
    val type = PlaceType.from(type) ?: return null
    val name = name?.takeIf { it.isNotBlank() } ?: return null
    val categoryId = category?.id
    val categoryName = category?.name
    return CatalogPlace(
        id = id,
        type = type,
        name = name,
        category = if (categoryId != null && categoryName != null) {
            CatalogCategory(categoryId, categoryName, category.slug.orEmpty())
        } else {
            null
        },
        district = district?.takeIf { it.isNotBlank() },
        latitude = latitude,
        longitude = longitude,
        mainImageUrl = mainImage?.takeIf { it.isNotBlank() },
        rating = rating,
        reviewCount = reviewCount ?: 0,
        isDemo = isDemo ?: false,
    )
}

fun PlaceDto.toCatalogDetail(): CatalogPlaceDetail {
    val summary = toCatalogPlaceOrNull() ?: throw ApiException.InvalidResponse()
    return CatalogPlaceDetail(
        summary = summary,
        description = description.orEmpty(),
        recommendations = recommendations.blankToNull(),
        address = address.blankToNull(),
        schedule = schedule.blankToNull(),
        phone = phone.blankToNull(),
        website = website.blankToNull(),
        referencePrice = referencePrice.blankToNull(),
        source = source.blankToNull(),
        images = images.orEmpty().mapNotNull { image ->
            val url = image.url?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            PlaceImage(url = url, description = image.description ?: summary.name, credit = image.credit.blankToNull())
        },
    )
}

fun PlacePageDto.toDomain(): CatalogPage = CatalogPage(
    places = data.orEmpty().mapNotNull { it.toCatalogPlaceOrNull() },
    page = page ?: 1,
    total = total ?: 0,
)

fun PlaceDto.toBusinessOrNull(): Business? {
    if (toCatalogPlaceOrNull() == null) return null
    return Business(
        detail = toCatalogDetail(),
        status = status ?: "PUBLICADO",
        requests = requests.orEmpty().mapNotNull { it.toDomainOrNull() },
    )
}

/** Nombre en español de cada campo que el responsable puede pedir cambiar. */
private val CHANGE_LABELS = linkedMapOf(
    "telefono" to "Teléfono",
    "horario" to "Horario",
    "sitioWeb" to "Sitio web",
    "descripcion" to "Descripción",
)

fun ChangeRequestDto.toDomainOrNull(): ChangeRequest? {
    val id = id ?: return null
    val readable = changes.orEmpty().entries.associate { (field, value) ->
        (CHANGE_LABELS[field] ?: field) to (value?.toString()?.takeIf { it.isNotBlank() } ?: "(vacío)")
    }
    return ChangeRequest(
        id = id,
        changes = readable,
        status = ChangeRequestStatus.from(status),
        rejectionReason = rejectionReason.blankToNull(),
        createdAt = createdAt,
    )
}

fun ChangeRequestDraft.toBody(): ChangeRequestBody = ChangeRequestBody(
    phone = phone,
    schedule = schedule,
    website = website,
    description = description,
)

private fun String?.blankToNull(): String? = this?.takeIf { it.isNotBlank() }
