package com.escapin.android.data.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import org.maplibre.spatialk.geojson.Position

private const val LOCATION_UPDATE_INTERVAL_MS = 3_000L
private const val LOCATION_MIN_DISTANCE_METERS = 5f

/** User location state via Android's [LocationManager] with no extra dependencies. */
@Stable
class UserLocationState internal constructor(initialPermission: Boolean) {
    var hasPermission: Boolean by mutableStateOf(initialPermission)
        internal set

    var position: Position? by mutableStateOf(null)
        internal set

    internal var requester: () -> Unit = {}

    fun requestPermission() = requester()
}

/**
 * Tracks user location while active once permission is granted.
 * Requires location permissions in the manifest.
 */
@SuppressLint("MissingPermission")
@Composable
fun rememberUserLocation(onPermissionResult: (Boolean) -> Unit = {}): UserLocationState {
    val context = LocalContext.current
    val currentOnResult by rememberUpdatedState(onPermissionResult)
    val state = remember { UserLocationState(context.hasLocationPermission()) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result.values.any { it }
        state.hasPermission = granted
        currentOnResult(granted)
    }

    SideEffect {
        state.requester = {
            launcher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    DisposableEffect(state.hasPermission) {
        if (!state.hasPermission) return@DisposableEffect onDispose {}

        val manager = context.getSystemService(LocationManager::class.java)
        val listener = createLocationListener { location ->
            state.position = Position(longitude = location.longitude, latitude = location.latitude)
        }

        // Only request GPS if fine permission is granted (Android 12+ throws SecurityException otherwise)
        val providers = availableProviders(context)

        // Request each provider separately so one failure does not block the others
        for (provider in providers) {
            requestProviderUpdates(manager, provider, listener, state)
        }

        onDispose { manager.removeUpdates(listener) }
    }

    return state
}

private fun createLocationListener(onLocation: (Location) -> Unit): LocationListener {
    return object : LocationListener {
        override fun onLocationChanged(location: Location) {
            onLocation(location)
        }

        // Required for older Android versions
        @Deprecated("Deprecated in Java", ReplaceWith("Unit"))
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) = Unit
    }
}

private fun availableProviders(context: Context): List<String> {
    val providers = mutableListOf<String>()
    if (context.hasFineLocationPermission()) {
        providers += LocationManager.GPS_PROVIDER
    }
    providers += LocationManager.NETWORK_PROVIDER
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        providers += LocationManager.FUSED_PROVIDER
    }
    return providers
}

@SuppressLint("MissingPermission")
private fun requestProviderUpdates(
    manager: LocationManager,
    provider: String,
    listener: LocationListener,
    state: UserLocationState,
) {
    try {
        if (!manager.isProviderEnabled(provider)) return
        if (state.position == null) {
            manager.getLastKnownLocation(provider)?.let(listener::onLocationChanged)
        }
        manager.requestLocationUpdates(
            provider,
            LOCATION_UPDATE_INTERVAL_MS,
            LOCATION_MIN_DISTANCE_METERS,
            listener,
            Looper.getMainLooper(),
        )
    } catch (_: SecurityException) {
        // Permission missing for this provider
    } catch (_: IllegalArgumentException) {
        // Provider unsupported on this device
    }
}

private fun Context.hasFineLocationPermission(): Boolean {
    return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
}

private fun Context.hasLocationPermission(): Boolean {
    return hasFineLocationPermission() ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
}