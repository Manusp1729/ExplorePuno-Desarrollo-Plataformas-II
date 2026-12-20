package co.bitfuse.roamready.data.mapper

import co.bitfuse.roamready.core.database.entity.ItineraryPlaceEntity
import co.bitfuse.roamready.core.database.entity.PlaceEntity
import co.bitfuse.roamready.core.database.entity.SavedPlaceEntity
import co.bitfuse.roamready.data.place.remote.PlaceDto
import co.bitfuse.roamready.domain.model.ItineraryPlace
import co.bitfuse.roamready.domain.model.Place
import co.bitfuse.roamready.domain.model.PlaceCategory

fun PlaceDto.toEntity(cachedAt: Long): PlaceEntity = PlaceEntity(
    id = id,
    cityId = cityId,
    name = name,
    description = description,
    category = category,
    imageUrl = imageUrl,
    rating = rating,
    lastUpdated = cachedAt,
)

fun PlaceEntity.toDomain(isSaved: Boolean): Place = Place(
    id = id,
    cityId = cityId,
    name = name,
    description = description,
    category = category.toPlaceCategory(),
    imageUrl = imageUrl,
    rating = rating,
    isSaved = isSaved,
)

fun PlaceEntity.toSavedEntity(savedAt: Long): SavedPlaceEntity = SavedPlaceEntity(
    placeId = id,
    cityId = cityId,
    name = name,
    description = description,
    category = category,
    imageUrl = imageUrl,
    rating = rating,
    savedAt = savedAt,
)

fun SavedPlaceEntity.toDomain(): Place = Place(
    id = placeId,
    cityId = cityId,
    name = name,
    description = description,
    category = category.toPlaceCategory(),
    imageUrl = imageUrl,
    rating = rating,
    isSaved = true,
)

fun SavedPlaceEntity.toItineraryEntity(
    itineraryId: String,
    position: Int,
    addedAt: Long,
): ItineraryPlaceEntity = ItineraryPlaceEntity(
    itineraryId = itineraryId,
    placeId = placeId,
    cityId = cityId,
    name = name,
    description = description,
    category = category,
    imageUrl = imageUrl,
    rating = rating,
    position = position,
    isVisited = false,
    addedAt = addedAt,
)

fun ItineraryPlaceEntity.toDomain(): ItineraryPlace = ItineraryPlace(
    place = Place(
        id = placeId,
        cityId = cityId,
        name = name,
        description = description,
        category = category.toPlaceCategory(),
        imageUrl = imageUrl,
        rating = rating,
        isSaved = true,
    ),
    position = position,
    isVisited = isVisited,
)

private fun String.toPlaceCategory(): PlaceCategory =
    runCatching { PlaceCategory.valueOf(uppercase()) }.getOrDefault(PlaceCategory.CULTURE)
