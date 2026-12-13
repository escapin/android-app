package com.escapin.android.ui.screens.pin.components

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.ui.components.AppTextField
import com.escapin.android.ui.screens.pin.PlaceSuggestion
import com.escapin.android.ui.screens.pin.suggestPlaces
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Elevation
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Spacing
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/** Search fields with suggestions */

private var photonDown by mutableStateOf(false)

internal fun resetPlaceSearch() {
    photonDown = false
}

private fun NetworkCapabilities?.isOnline(): Boolean {
    return this?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
}

@Composable
private fun rememberIsOnline(): Boolean {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(ConnectivityManager::class.java) }
    var online by remember { mutableStateOf(manager.getNetworkCapabilities(manager.activeNetwork).isOnline()) }

    DisposableEffect(manager) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                online = capabilities.isOnline()
            }
            override fun onLost(network: Network) { online = false }
        }
        manager.registerDefaultNetworkCallback(callback)
        onDispose { manager.unregisterNetworkCallback(callback) }
    }
    return online
}

/** Search bar with suggestions below it */
@Composable
fun PlaceSearchField(lat: Double, lon: Double, onPick: (PlaceSuggestion) -> Unit, modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<PlaceSuggestion>>(emptyList()) }
    var empty by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current

    val online = LocalInspectionMode.current || rememberIsOnline()
    if (!online || photonDown) return

    LaunchedEffect(query) {
        empty = false
        if (query.trim().length < 3 || query == picked) {
            results = emptyList()
            return@LaunchedEffect
        }

        delay(300.milliseconds) // Pause in typing
        val found = suggestPlaces(query.trim(), lat, lon)
        if (found == null) {
            photonDown = true
            return@LaunchedEffect
        }
        results = found
        empty = found.isEmpty()
    }

    Column(modifier) {
        AppTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.map_search_placeholder),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        )
        if (results.isNotEmpty() || empty) {
            Surface(color = AppTheme.colors.surface, shape = Shapes.medium, shadowElevation = Elevation.floating) {
                Column {
                    if (empty) {
                        Text(stringResource(R.string.map_search_empty), Modifier.padding(Spacing.m))
                    }
                    results.forEach { place ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    picked = place.name
                                    query = place.name
                                    results = emptyList()
                                    focus.clearFocus()
                                    onPick(place)
                                }
                                .padding(horizontal = Spacing.m, vertical = Spacing.s),
                        ) {
                            Text(place.name, style = AppTheme.typography.titleMedium, color = AppTheme.colors.ink)
                            Text(place.detail, style = AppTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
                        }
                        HorizontalDivider(color = AppTheme.colors.divider)
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PlaceSearchFieldPreview() {
    AppTheme {
        PlaceSearchField(lat = 43.3183, lon = -1.9812, onPick = {})
    }
}
