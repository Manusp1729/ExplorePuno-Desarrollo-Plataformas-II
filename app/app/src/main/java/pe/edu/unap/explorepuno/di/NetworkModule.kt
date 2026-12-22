package pe.edu.unap.explorepuno.di

import pe.edu.unap.explorepuno.BuildConfig
import pe.edu.unap.explorepuno.core.network.AuthInterceptor
import pe.edu.unap.explorepuno.core.network.CatalogApi
import pe.edu.unap.explorepuno.core.network.ConnectivityNetworkMonitor
import pe.edu.unap.explorepuno.core.network.DemoCatalogDataSource
import pe.edu.unap.explorepuno.core.network.AdminApi
import pe.edu.unap.explorepuno.core.network.CommunityApi
import pe.edu.unap.explorepuno.core.network.ExplorePunoApi
import pe.edu.unap.explorepuno.core.network.ItinerariesApi
import pe.edu.unap.explorepuno.core.network.NetworkMonitor
import pe.edu.unap.explorepuno.core.network.TravelApiService
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Red de la app: Retrofit + OkHttp hacia el backend propio (BuildConfig.API_BASE_URL).
 * Cada módulo agrega aquí su interfaz, por ejemplo:
 *   @Provides @Singleton fun provideLugaresApi(retrofit: Retrofit): LugaresApi = retrofit.create(LugaresApi::class.java)
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideOkHttpClient(authInterceptor: AuthInterceptor): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            // En debug se ven método, ruta y estado en Logcat; nunca cuerpos ni el token.
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Provides
    @Singleton
    fun provideExplorePunoApi(retrofit: Retrofit): ExplorePunoApi = retrofit.create(ExplorePunoApi::class.java)

    @Provides
    @Singleton
    fun provideCatalogApi(retrofit: Retrofit): CatalogApi = retrofit.create(CatalogApi::class.java)

    @Provides
    @Singleton
    fun provideItinerariesApi(retrofit: Retrofit): ItinerariesApi = retrofit.create(ItinerariesApi::class.java)

    @Provides
    @Singleton
    fun provideCommunityApi(retrofit: Retrofit): CommunityApi = retrofit.create(CommunityApi::class.java)

    @Provides
    @Singleton
    fun provideAdminApi(retrofit: Retrofit): AdminApi = retrofit.create(AdminApi::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkBindingsModule {
    /**
     * Datos de muestra de RoamReady (ciudades). Explorar ya usa GET /lugares con CatalogApi;
     * esto queda solo para Favoritos e Itinerarios hasta que I3 e I4 los conecten al backend.
     */
    @Binds
    @Singleton
    abstract fun bindTravelApiService(implementation: DemoCatalogDataSource): TravelApiService

    @Binds
    @Singleton
    abstract fun bindNetworkMonitor(implementation: ConnectivityNetworkMonitor): NetworkMonitor
}
