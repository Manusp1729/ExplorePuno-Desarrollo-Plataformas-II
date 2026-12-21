package pe.edu.unap.explorepuno.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import pe.edu.unap.explorepuno.core.location.AndroidLocationProvider
import pe.edu.unap.explorepuno.core.location.LocationProvider

/** Ubicación del dispositivo (I3). En las pruebas se reemplaza por una posición fija. */
@Module
@InstallIn(SingletonComponent::class)
abstract class LocationModule {
    @Binds
    @Singleton
    abstract fun bindLocationProvider(implementation: AndroidLocationProvider): LocationProvider
}
