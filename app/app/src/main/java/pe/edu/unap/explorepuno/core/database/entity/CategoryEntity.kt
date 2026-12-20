package pe.edu.unap.explorepuno.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Copia local de GET /categorias. Solo es caché: la fuente de verdad es el servidor. */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val slug: String,
    val type: String,
    val description: String?,
    val cachedAt: Long,
)
