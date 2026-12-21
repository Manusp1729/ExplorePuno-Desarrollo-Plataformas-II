package pe.edu.unap.explorepuno.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import pe.edu.unap.explorepuno.core.database.dao.CategoryDao
import pe.edu.unap.explorepuno.core.database.dao.CityDao
import pe.edu.unap.explorepuno.core.database.dao.ItineraryDao
import pe.edu.unap.explorepuno.core.database.dao.PlaceDao
import pe.edu.unap.explorepuno.core.database.dao.SavedPlaceDao
import pe.edu.unap.explorepuno.core.database.dao.SyncDao
import pe.edu.unap.explorepuno.core.database.entity.CategoryEntity
import pe.edu.unap.explorepuno.core.database.entity.CityEntity
import pe.edu.unap.explorepuno.core.database.entity.ItineraryEntity
import pe.edu.unap.explorepuno.core.database.entity.ItineraryPlaceEntity
import pe.edu.unap.explorepuno.core.database.entity.PlaceEntity
import pe.edu.unap.explorepuno.core.database.entity.SavedPlaceEntity
import pe.edu.unap.explorepuno.core.database.entity.SyncLogEntity

@Database(
    entities = [
        CityEntity::class,
        PlaceEntity::class,
        SavedPlaceEntity::class,
        ItineraryEntity::class,
        ItineraryPlaceEntity::class,
        SyncLogEntity::class,
        CategoryEntity::class,
    ],
    // v2: tabla categories (caché de GET /categorias).
    version = 2,
    exportSchema = true,
)
/**
 * Base local de la app. Solo es caché ligera (guía §9): los datos de negocio viven en el servidor,
 * así que al cambiar de versión se borra y se vuelve a llenar desde la API.
 */
@TypeConverters(RoamReadyTypeConverters::class)
abstract class RoamReadyDatabase : RoomDatabase() {
    abstract fun cityDao(): CityDao
    abstract fun placeDao(): PlaceDao
    abstract fun savedPlaceDao(): SavedPlaceDao
    abstract fun itineraryDao(): ItineraryDao
    abstract fun syncDao(): SyncDao
    abstract fun categoryDao(): CategoryDao
}
