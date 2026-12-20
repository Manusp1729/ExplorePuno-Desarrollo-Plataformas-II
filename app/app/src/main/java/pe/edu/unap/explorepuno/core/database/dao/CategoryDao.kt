package pe.edu.unap.explorepuno.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import pe.edu.unap.explorepuno.core.database.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY type, name")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Upsert
    suspend fun upsertAll(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()

}
