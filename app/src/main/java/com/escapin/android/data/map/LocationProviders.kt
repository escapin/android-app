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
import androidx.core.content.ContextCompat

/** Location manager helpers: providers, updates and permissions */

private const val LOCATION_UPDATE_INTERVAL_MS = 3_000L

private const val LOCATION_MIN_DISTANCE_METERS = 5f

internal fun createLocationListener(onLocation: (Location) -> Unit): LocationListener {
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

internal fun availableProviders(context: Context): List<String> {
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
internal fun requestProviderUpdates(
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

internal fun Context.hasLocationPermission(): Boolean {
    return hasFineLocationPermission() ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
}
