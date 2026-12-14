package com.escapin.android.ui.screens.pin

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.net.Uri
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Place search (Photon) and place name lookup (Geocoder) for pins */

data class PlaceSuggestion(val name: String, val detail: String, val latitude: Double, val longitude: Double)

internal fun samePlace(lat: Double, lon: Double, p: PlaceSuggestion): Boolean {
    return abs(lat - p.latitude) < 0.003 && abs(lon - p.longitude) < 0.003
}

internal suspend fun suggestPlaces(query: String, lat: Double, lon: Double): List<PlaceSuggestion>? {
    return withContext(Dispatchers.IO) {
        runCatching {
            val url =
                "https://photon.komoot.io/api/?q=${Uri.encode(query)}&limit=5&lang=fr&lat=$lat&lon=$lon"

            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 2_000
            connection.readTimeout = 3_000
            connection.setRequestProperty("User-Agent", "Escapin-Android")

            val body = try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${connection.responseCode}")
                connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }
            val json = JSONObject(body)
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

@Suppress("DEPRECATION")
internal suspend fun placeName(context: Context, lat: Double, lon: Double): String? = withContext(Dispatchers.IO) {
    runCatching {
        Geocoder(context)
            .getFromLocation(lat, lon, 1)
            ?.firstOrNull()
            ?.label()
    }.getOrNull()
}

private fun Address.label(): String? {
    val placeName = featureName?.takeIf { name ->
        name.length > 3 && name.none { it.isDigit() }
    }

    return placeName ?: locality ?: subAdminArea ?: adminArea
}
