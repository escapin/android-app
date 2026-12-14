package com.escapin.android.data.pin

import android.content.Context
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Finds the place name and country code of a position */

data class ResolvedPlace(val place: String?, val countryCode: String?)

/** Finds the city and country of a position, for the "place" and "countryCode" fields */
class PlaceResolver(context: Context) {
    private val appContext = context.applicationContext

    @Suppress("DEPRECATION")
    suspend fun resolve(latitude: Double, longitude: Double): ResolvedPlace? = withContext(Dispatchers.IO) {
        runCatching {
            Geocoder(appContext)
                .getFromLocation(latitude, longitude, 1)
                ?.firstOrNull()
                ?.let { address ->
                    ResolvedPlace(
                        place = listOfNotNull(address.locality ?: address.subAdminArea, address.countryName)
                            .joinToString(", ")
                            .take(300)
                            .ifEmpty { null },
                        countryCode = address.countryCode?.takeIf { it.length == 2 },
                    )
                }
        }.getOrNull()
    }
}
