package com.escapin.android.ui.screens.pin

import androidx.compose.ui.unit.dp
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.Position
import kotlinx.coroutines.launch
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
            connection.connectTimeout = 5_000
            connection.readTimeout = 5_000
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


/** Search bar with suggestions below it */
@Composable
fun PlaceSearchField(lat: Double, lon: Double, onPick: (PlaceSuggestion) -> Unit, modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<PlaceSuggestion>>(emptyList()) }
    var empty by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current

    LaunchedEffect(query) {
        empty = false
        if (query.trim().length < 3 || query == picked) {
            results = emptyList()
            return@LaunchedEffect
        }

        delay(400.milliseconds) // Pause in typing
        val found = suggestPlaces(query.trim(), lat, lon)
        results = found ?: emptyList()
        empty = found?.isEmpty() == true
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
