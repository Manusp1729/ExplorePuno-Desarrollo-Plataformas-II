package co.bitfuse.roamready.data.mapper

import co.bitfuse.roamready.core.database.entity.CityEntity
import co.bitfuse.roamready.data.city.remote.CityDto
import co.bitfuse.roamready.domain.model.CachePolicy
import co.bitfuse.roamready.domain.model.City

fun CityDto.toEntity(cachedAt: Long): CityEntity = CityEntity(
    id = id,
    name = name,
    country = country,
    description = description,
    imageUrl = imageUrl,
    travelTips = travelTips,
    lastUpdated = cachedAt,
)

fun CityEntity.toDomain(cachePolicy: CachePolicy, now: Long): City = City(
    id = id,
    name = name,
    country = country,
    description = description,
    imageUrl = imageUrl,
    travelTips = travelTips,
    lastUpdated = lastUpdated,
    cacheStatus = cachePolicy.statusFor(lastUpdated = lastUpdated, now = now),
)
