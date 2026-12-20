package pe.edu.unap.explorepuno.data.mapper

import pe.edu.unap.explorepuno.core.database.entity.CategoryEntity
import pe.edu.unap.explorepuno.data.category.remote.CategoryDto
import pe.edu.unap.explorepuno.domain.model.Category
import pe.edu.unap.explorepuno.domain.model.CategoryType

/** Descarta las categorías incompletas en vez de fallar toda la lista. */
fun CategoryDto.toEntityOrNull(cachedAt: Long): CategoryEntity? {
    val parsedType = CategoryType.entries.firstOrNull { it.name == type } ?: return null
    return CategoryEntity(
        id = id ?: return null,
        name = name ?: return null,
        slug = slug ?: return null,
        type = parsedType.name,
        description = description,
        cachedAt = cachedAt,
    )
}

fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    slug = slug,
    type = CategoryType.valueOf(type),
    description = description,
)
