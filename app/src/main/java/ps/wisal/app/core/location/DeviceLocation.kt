package ps.wisal.app.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/**
 * One-shot device location with no Google Play Services. Used only when the
 * user taps "موقعي الحالي" inside the location picker; permission is requested
 * at that moment and never earlier.
 */
object DeviceLocation {
    const val FINE = Manifest.permission.ACCESS_FINE_LOCATION
    const val COARSE = Manifest.permission.ACCESS_COARSE_LOCATION

    val permissions: Array<String> = arrayOf(FINE, COARSE)

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, FINE) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, COARSE) == PackageManager.PERMISSION_GRANTED

    /**
     * Returns a recent fix: a fresh reading when one arrives within 7 seconds,
     * else the best last-known location, else null.
     */
    @SuppressLint("MissingPermission")
    suspend fun current(context: Context): Location? {
        if (!hasPermission(context)) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = runCatching { manager.getProviders(true) }.getOrDefault(emptyList())
        if (providers.isEmpty()) return null
        val lastKnown = providers
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }
        val fresh = withTimeoutOrNull(7_000) { requestSingle(context, manager, providers) }
        return listOfNotNull(fresh, lastKnown).maxByOrNull { it.time }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingle(
        context: Context,
        manager: LocationManager,
        providers: List<String>,
    ): Location? {
        val provider = providers.firstOrNull { it == LocationManager.GPS_PROVIDER } ?: providers.first()
        return suspendCancellableCoroutine { continuation ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val signal = CancellationSignal()
                continuation.invokeOnCancellation { runCatching { signal.cancel() } }
                runCatching {
                    manager.getCurrentLocation(provider, signal, context.mainExecutor) { location ->
                        if (continuation.isActive) continuation.resume(location)
                    }
                }.onFailure {
                    if (continuation.isActive) continuation.resume(null)
                }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        runCatching { manager.removeUpdates(this) }
                        if (continuation.isActive) continuation.resume(location)
                    }

                    override fun onProviderEnabled(provider: String) = Unit

                    override fun onProviderDisabled(provider: String) = Unit

                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                }
                continuation.invokeOnCancellation { runCatching { manager.removeUpdates(listener) } }
                runCatching {
                    manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                }.onFailure {
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        }
    }
}
