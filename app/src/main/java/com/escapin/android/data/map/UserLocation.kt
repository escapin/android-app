package com.escapin.android.data.map

import android.Manifest
import android.annotation.SuppressLint
import android.location.LocationManager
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
import org.maplibre.spatialk.geojson.Position

/** User location state via Android's [LocationManager] with no extra dependencies */

@Stable
class UserLocationState internal constructor(initialPermission: Boolean) {
    var hasPermission: Boolean by mutableStateOf(initialPermission)
        internal set

    var position: Position? by mutableStateOf(null)
        internal set

    internal var requester: () -> Unit = {}

    fun requestPermission() = requester()
}

/** Tracks the user location while active; needs location permissions in the manifest */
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
