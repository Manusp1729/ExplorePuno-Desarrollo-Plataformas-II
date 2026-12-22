package pe.edu.unap.explorepuno.data.repository

import androidx.room.withTransaction
import pe.edu.unap.explorepuno.core.common.dispatcher.IoDispatcher
import pe.edu.unap.explorepuno.core.common.time.Clock
import pe.edu.unap.explorepuno.core.database.ExplorePunoDatabase
import pe.edu.unap.explorepuno.core.database.dao.CategoryDao
import pe.edu.unap.explorepuno.core.network.ExplorePunoApi
import pe.edu.unap.explorepuno.core.network.apiCall
import pe.edu.unap.explorepuno.data.mapper.toDomain
import pe.edu.unap.explorepuno.data.mapper.toEntityOrNull
import pe.edu.unap.explorepuno.domain.model.Category
import pe.edu.unap.explorepuno.domain.repository.CategoryRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Patrón de "Room solo como caché" para seguir en los demás módulos:
 * la pantalla observa Room; refresh() trae los datos del servidor por Retrofit y reemplaza la
 * caché. Sin red, la pantalla sigue mostrando lo último que llegó y refresh() devuelve el error.
 */
class CategoryRepositoryImpl @Inject constructor(
    private val api: ExplorePunoApi,
    private val database: ExplorePunoDatabase,
    private val categoryDao: CategoryDao,
    private val clock: Clock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : CategoryRepository {
    override fun observeCategories(): Flow<List<Category>> =
        categoryDao.observeCategories().map { list -> list.map { it.toDomain() } }

    override suspend fun refreshCategories(): Result<Unit> = withContext(ioDispatcher) {
        apiCall { api.getCategories() }.mapCatching { response ->
            val now = clock.currentTimeMillis()
            val entities = response.data.orEmpty().mapNotNull { it.toEntityOrNull(now) }
            database.withTransaction {
                categoryDao.deleteAll()
                categoryDao.upsertAll(entities)
            }
        }
    }
}
