package co.bitfuse.roamready.di

import co.bitfuse.roamready.core.network.FakeNetworkMonitor
import co.bitfuse.roamready.core.network.FakeTravelApiService
import co.bitfuse.roamready.core.network.NetworkMonitor
import co.bitfuse.roamready.core.network.TravelApiService
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkModule {
    @Binds
    @Singleton
    abstract fun bindTravelApiService(implementation: FakeTravelApiService): TravelApiService

    @Binds
    @Singleton
    abstract fun bindNetworkMonitor(implementation: FakeNetworkMonitor): NetworkMonitor
}
