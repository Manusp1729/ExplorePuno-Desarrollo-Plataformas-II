package pe.edu.unap.explorepuno.di

import android.content.Context
import androidx.room.Room
import pe.edu.unap.explorepuno.core.database.RoamReadyDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): RoamReadyDatabase =
        Room.databaseBuilder(context, RoamReadyDatabase::class.java, "explorepuno.db")
            // Room es solo caché: si cambia el esquema se borra y se vuelve a llenar desde el servidor.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides fun provideCityDao(database: RoamReadyDatabase) = database.cityDao()
    @Provides fun providePlaceDao(database: RoamReadyDatabase) = database.placeDao()
    @Provides fun provideSavedPlaceDao(database: RoamReadyDatabase) = database.savedPlaceDao()
    @Provides fun provideItineraryDao(database: RoamReadyDatabase) = database.itineraryDao()
    @Provides fun provideSyncDao(database: RoamReadyDatabase) = database.syncDao()
    @Provides fun provideCategoryDao(database: RoamReadyDatabase) = database.categoryDao()
}
