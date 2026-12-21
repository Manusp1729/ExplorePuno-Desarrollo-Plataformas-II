package pe.edu.unap.explorepuno.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import pe.edu.unap.explorepuno.domain.model.GeoPoint
import pe.edu.unap.explorepuno.domain.model.LocationResult

/**
 * Posición actual del dispositivo (I3, RF-06). Solo se usa dentro de la app para centrar el mapa y
 * calcular distancias: nunca se envía al servidor ni se guarda (RNF-05, privacidad de la ubicación).
 */
interface LocationProvider {
    fun hasPermission(): Boolean
    suspend fun currentLocation(): LocationResult
}

/** Usa el LocationManager del sistema: no necesita Google Play Services, así funciona en cualquier emulador. */
@Singleton
class AndroidLocationProvider @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : LocationProvider {
    private val manager: LocationManager? = context.getSystemService(LocationManager::class.java)

    override fun hasPermission(): Boolean =
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION).any {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

    @SuppressLint("MissingPermission") // Se comprueba con hasPermission() antes de pedir la posición.
    override suspend fun currentLocation(): LocationResult {
        if (!hasPermission()) return LocationResult.PermissionDenied
        val lm = manager ?: return LocationResult.Disabled
        if (!LocationManagerCompat.isLocationEnabled(lm)) return LocationResult.Disabled

        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        if (providers.isEmpty()) return LocationResult.Disabled

        // Primero se intenta una posición nueva; si no llega en 12 s, la última conocida reciente.
        for (provider in providers) {
            val fresh = withTimeoutOrNull(TIMEOUT_MILLIS) { requestOnce(lm, provider) }
            if (fresh != null) return LocationResult.Found(fresh.toPoint())
        }
        val lastKnown = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .filter { System.currentTimeMillis() - it.time < MAX_LAST_KNOWN_AGE_MILLIS }
            .maxByOrNull { it.time }
        return lastKnown?.let { LocationResult.Found(it.toPoint()) } ?: LocationResult.NoSignal
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestOnce(lm: LocationManager, provider: String): Location? =
        suspendCancellableCoroutine { continuation ->
            val cancellation = android.os.CancellationSignal()
            continuation.invokeOnCancellation { cancellation.cancel() }
            try {
                LocationManagerCompat.getCurrentLocation(lm, provider, cancellation, ContextCompat.getMainExecutor(context)) {
                    if (continuation.isActive) continuation.resume(it)
                }
            } catch (_: SecurityException) {
                if (continuation.isActive) continuation.resume(null)
            } catch (_: IllegalArgumentException) {
                if (continuation.isActive) continuation.resume(null)
            }
        }

    private fun Location.toPoint() = GeoPoint(latitude, longitude)

    private companion object {
        const val TIMEOUT_MILLIS = 12_000L
        const val MAX_LAST_KNOWN_AGE_MILLIS = 10 * 60 * 1000L
    }
}
