package com.escapin.android.ui.screens.pin

import android.net.NetworkCapabilities
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import com.escapin.android.R
import com.escapin.android.ui.components.*
import com.escapin.android.ui.theme.*
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.time.Duration.Companion.milliseconds
import android.net.ConnectivityManager
import android.net.Network
import kotlin.time.Duration.Companion.milliseconds

data class PlaceSuggestion(val name: String, val detail: String, val latitude: Double, val longitude: Double)

internal fun samePlace(lat: Double, lon: Double, p: PlaceSuggestion): Boolean {
    return abs(lat - p.latitude) < 0.003 && abs(lon - p.longitude) < 0.003
}

/** Photon (OpenStreetMap data): Suggestions whilst searching */
private suspend fun suggestPlaces(query: String, lat: Double, lon: Double): List<PlaceSuggestion>? {
    return withContext(Dispatchers.IO) {
        runCatching {
            val url =
                "https://photon.komoot.io/api/?q=${Uri.encode(query)}&limit=5&lang=fr&lat=$lat&lon=$lon"

            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 2_000
            connection.readTimeout = 3_000
            connection.setRequestProperty("User-Agent", "Escapin-Android")

            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val features = json.getJSONArray("features")

            (0 until features.length()).mapNotNull { i ->
                val feature = features.getJSONObject(i)
                val p = feature.getJSONObject("properties")
                val c = feature.getJSONObject("geometry").getJSONArray("coordinates")
                val name = p.optString("name").ifEmpty { p.optString("street") }

                if (name.isEmpty()) return@mapNotNull null
                val detail = listOf("city", "state", "country")
                    .map { p.optString(it) }
                    .filter { it.isNotEmpty() && it != name }
                    .distinct()
                    .joinToString(", ")

                PlaceSuggestion(name, detail, c.getDouble(1), c.getDouble(0))
            }
        }.getOrNull()
    }
}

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

    val online = rememberIsOnline()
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
