package co.bitfuse.roamready.di

import co.bitfuse.roamready.core.common.dispatcher.DefaultDispatcher
import co.bitfuse.roamready.core.common.dispatcher.IoDispatcher
import co.bitfuse.roamready.core.common.time.Clock
import co.bitfuse.roamready.core.common.time.SystemClock
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DispatcherModule {
    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @DefaultDispatcher
    fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Provides
    @Singleton
    fun provideClock(): Clock = SystemClock()
}
