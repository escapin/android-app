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

data class PlaceSuggestion(val name: String, val detail: String, val latitude: Double, val longitude: Double)

internal fun samePlace(lat: Double, lon: Double, p: PlaceSuggestion) =
    abs(lat - p.latitude) < 0.003 && abs(lon - p.longitude) < 0.003

// Photon (données OpenStreetMap) : conçu pour les suggestions pendant la frappe. null = échec réseau.
private suspend fun suggestPlaces(query: String, lat: Double, lon: Double): List<PlaceSuggestion>? =
    withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://photon.komoot.io/api/?q=${Uri.encode(query)}&limit=5&lang=fr&lat=$lat&lon=$lon"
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
                    .map { p.optString(it) }.filter { it.isNotEmpty() && it != name }.distinct().joinToString(", ")
                PlaceSuggestion(name, detail, c.getDouble(1), c.getDouble(0))
            }
        }.getOrNull()
    }

/** Barre de recherche avec suggestions en dessous. [lat]/[lon] favorisent les lieux proches. */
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
        delay(400) // on attend une pause dans la frappe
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
                            Modifier.fillMaxWidth().clickable {
                                picked = place.name
                                query = place.name
                                results = emptyList()
                                focus.clearFocus()
                                onPick(place)
                            }.padding(horizontal = Spacing.m, vertical = Spacing.s),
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

/** Crédit obligatoire (licence OpenStreetMap) : discret mais lisible. */
@Composable
internal fun MapCredit(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Text(
        text = "OpenFreeMap © OpenMapTiles © OpenStreetMap",
        modifier = modifier
            .clickable { uriHandler.openUri("https://www.openstreetmap.org/copyright") }
            .padding(horizontal = Spacing.s, vertical = Spacing.xs),
        style = AppTheme.typography.labelSmall.copy(fontSize = 8.sp),
        color = AppTheme.colors.textSecondary.copy(alpha = 0.6f),
    )
}

/** Carte plein écran pour placer le pin précisément. */
@Composable
fun PinPickerDialog(
    latitude: Double,
    longitude: Double,
    onConfirm: (Double, Double, PlaceSuggestion?) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        var picked by remember { mutableStateOf<PlaceSuggestion?>(null) }
        val style = remember { context.assets.open("map_style.json").bufferedReader().use { it.readText() } }
        val mapState = rememberMapState(
            baseStyle = BaseStyle.Json(style),
            initialCameraPosition = CameraPosition(center = Position(longitude = longitude, latitude = latitude), zoom = 14.0),
        ) {}

        Box(Modifier.fillMaxSize().background(AppTheme.colors.backgroundWarm)) {
            MaplibreMap(modifier = Modifier.fillMaxSize(), state = mapState, overlay = {})
            // La pointe du pin est au centre exact de la carte.
            androidx.compose.foundation.Image(
                painterResource(R.drawable.ic_pin_mine),
                null,
                Modifier.align(Alignment.Center).offset(y = (-19).dp).size(28.dp, 38.dp),
            )
            Row(Modifier.padding(Spacing.s), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                AppButton(text = "✕", onClick = onDismiss, variant = AppButtonVariant.White)
                PlaceSearchField(latitude, longitude, modifier = Modifier.weight(1f), onPick = { place ->
                    picked = place
                    scope.launch {
                        mapState.animateCamera(
                            CameraUpdate(center = Position(longitude = place.longitude, latitude = place.latitude), zoom = 16.0),
                        )
                    }
                })
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                MapCredit()
                AppButton(
                    text = stringResource(R.string.add_pin_move_confirm),
                    onClick = {
                        val c = mapState.cameraPosition.center
                        onConfirm(c.latitude, c.longitude, picked?.takeIf { samePlace(c.latitude, c.longitude, it) })
                    },
                    modifier = Modifier.fillMaxWidth().padding(Spacing.m),
                    size = AppButtonSize.L,
                )
            }
        }
    }
}
