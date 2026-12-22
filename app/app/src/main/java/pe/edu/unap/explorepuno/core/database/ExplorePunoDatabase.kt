package pe.edu.unap.explorepuno.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import pe.edu.unap.explorepuno.core.database.dao.CategoryDao
import pe.edu.unap.explorepuno.core.database.entity.CategoryEntity

@Database(
    entities = [
        CategoryEntity::class,
    ],
    // v2: tabla categories (caché de GET /categorias).
    // v3: se quitan las tablas de la plantilla RoamReady (ciudades, lugares locales, sincronización).
    version = 3,
    exportSchema = true,
)
/**
 * Base local de la app. Solo es caché ligera (guía §9): los datos de negocio viven en el servidor,
 * así que al cambiar de versión se borra y se vuelve a llenar desde la API.
 */
abstract class ExplorePunoDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
}
