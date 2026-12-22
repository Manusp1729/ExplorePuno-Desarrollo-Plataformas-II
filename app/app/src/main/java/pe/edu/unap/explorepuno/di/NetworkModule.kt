package pe.edu.unap.explorepuno.di

import pe.edu.unap.explorepuno.BuildConfig
import pe.edu.unap.explorepuno.core.network.AuthInterceptor
import pe.edu.unap.explorepuno.data.remote.api.CatalogApi
import pe.edu.unap.explorepuno.data.remote.api.AdminApi
import pe.edu.unap.explorepuno.data.remote.api.CommunityApi
import pe.edu.unap.explorepuno.data.remote.api.AuthApi
import pe.edu.unap.explorepuno.data.remote.api.CategoryApi
import pe.edu.unap.explorepuno.data.remote.api.ItinerariesApi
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
    fun provideAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideCategoryApi(retrofit: Retrofit): CategoryApi = retrofit.create(CategoryApi::class.java)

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
