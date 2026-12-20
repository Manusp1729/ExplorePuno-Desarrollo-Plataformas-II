package pe.edu.unap.explorepuno.domain.repository

import pe.edu.unap.explorepuno.domain.model.Category
import kotlinx.coroutines.flow.Flow

/** Categorías de atractivos y negocios. Se leen de la caché (Room) y se actualizan desde la API. */
interface CategoryRepository {
    fun observeCategories(): Flow<List<Category>>
    suspend fun refreshCategories(): Result<Unit>
}
