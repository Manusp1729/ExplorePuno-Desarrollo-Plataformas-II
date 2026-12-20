package pe.edu.unap.explorepuno.data.mapper

import pe.edu.unap.explorepuno.core.database.entity.CityEntity
import pe.edu.unap.explorepuno.data.city.remote.CityDto
import pe.edu.unap.explorepuno.domain.model.CachePolicy
import pe.edu.unap.explorepuno.domain.model.City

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
