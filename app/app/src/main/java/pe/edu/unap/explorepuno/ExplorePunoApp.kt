package pe.edu.unap.explorepuno

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import dagger.hilt.android.HiltAndroidApp
import okhttp3.OkHttpClient

/**
 * Arranca Hilt: desde aquí se crean los objetos que piden los ViewModels y repositorios.
 * También configura Coil, que descarga las fotos de los lugares.
 */
@HiltAndroidApp
class ExplorePunoApp : Application(), ImageLoaderFactory {

    /**
     * Las fotos vienen de Wikimedia Commons, que rechaza (403) las descargas con un User-Agent
     * genérico como «okhttp/4.x» y pide que cada app se identifique.
     */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .okHttpClient {
            OkHttpClient.Builder()
                .addInterceptor { chain ->
                    chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
                }
                .build()
        }
        .build()

    private companion object {
        const val USER_AGENT = "ExplorePuno/${BuildConfig.VERSION_NAME} (app Android, proyecto universitario UNA Puno)"
    }
}
