package pe.edu.unap.explorepuno.di

import android.content.Context
import androidx.room.Room
import pe.edu.unap.explorepuno.core.database.ExplorePunoDatabase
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
    fun provideDatabase(@ApplicationContext context: Context): ExplorePunoDatabase =
        Room.databaseBuilder(context, ExplorePunoDatabase::class.java, "explorepuno.db")
            // Room es solo caché: si cambia el esquema se borra y se vuelve a llenar desde el servidor.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides fun provideCategoryDao(database: ExplorePunoDatabase) = database.categoryDao()
}
