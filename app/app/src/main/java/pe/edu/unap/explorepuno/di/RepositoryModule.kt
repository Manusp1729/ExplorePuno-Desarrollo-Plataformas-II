package pe.edu.unap.explorepuno.di

import pe.edu.unap.explorepuno.data.repository.AuthRepositoryImpl
import pe.edu.unap.explorepuno.data.repository.CatalogRepositoryImpl
import pe.edu.unap.explorepuno.data.repository.CategoryRepositoryImpl
import pe.edu.unap.explorepuno.data.repository.CityRepositoryImpl
import pe.edu.unap.explorepuno.data.repository.ItineraryRepositoryImpl
import pe.edu.unap.explorepuno.data.repository.PlaceRepositoryImpl
import pe.edu.unap.explorepuno.data.repository.SavedPlaceRepositoryImpl
import pe.edu.unap.explorepuno.data.repository.SettingsRepositoryImpl
import pe.edu.unap.explorepuno.data.repository.AdminRepositoryImpl
import pe.edu.unap.explorepuno.data.repository.CommunityRepositoryImpl
import pe.edu.unap.explorepuno.data.repository.SyncRepositoryImpl
import pe.edu.unap.explorepuno.data.repository.TripRepositoryImpl
import pe.edu.unap.explorepuno.domain.repository.AuthRepository
import pe.edu.unap.explorepuno.domain.repository.CatalogRepository
import pe.edu.unap.explorepuno.domain.repository.CategoryRepository
import pe.edu.unap.explorepuno.domain.repository.CityRepository
import pe.edu.unap.explorepuno.domain.repository.ItineraryRepository
import pe.edu.unap.explorepuno.domain.repository.PlaceRepository
import pe.edu.unap.explorepuno.domain.repository.SavedPlaceRepository
import pe.edu.unap.explorepuno.domain.repository.SettingsRepository
import pe.edu.unap.explorepuno.domain.repository.AdminRepository
import pe.edu.unap.explorepuno.domain.repository.CommunityRepository
import pe.edu.unap.explorepuno.domain.repository.SyncRepository
import pe.edu.unap.explorepuno.domain.repository.TripRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindCityRepository(impl: CityRepositoryImpl): CityRepository
    @Binds @Singleton abstract fun bindPlaceRepository(impl: PlaceRepositoryImpl): PlaceRepository
    @Binds @Singleton abstract fun bindSavedPlaceRepository(impl: SavedPlaceRepositoryImpl): SavedPlaceRepository
    @Binds @Singleton abstract fun bindItineraryRepository(impl: ItineraryRepositoryImpl): ItineraryRepository
    @Binds @Singleton abstract fun bindSyncRepository(impl: SyncRepositoryImpl): SyncRepository
    @Binds @Singleton abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
    @Binds @Singleton abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository
    @Binds @Singleton abstract fun bindCategoryRepository(impl: CategoryRepositoryImpl): CategoryRepository
    @Binds @Singleton abstract fun bindCatalogRepository(impl: CatalogRepositoryImpl): CatalogRepository
    @Binds @Singleton abstract fun bindTripRepository(impl: TripRepositoryImpl): TripRepository
    @Binds @Singleton abstract fun bindCommunityRepository(impl: CommunityRepositoryImpl): CommunityRepository
    @Binds @Singleton abstract fun bindAdminRepository(impl: AdminRepositoryImpl): AdminRepository
}
