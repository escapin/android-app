package com.escapin.android.ui.screens.pin

import android.content.Context
import android.net.Uri
import androidx.exifinterface.media.ExifInterface

/** Reads GPS position and date from photo EXIF data */

internal fun readGps(context: Context, uri: Uri): Pair<Double, Double>? = runCatching {
    context.contentResolver.openInputStream(uri)?.use { stream ->
        val latLong = ExifInterface(stream).latLong
        if (latLong != null && (latLong[0] != 0.0 || latLong[1] != 0.0)) {
            latLong[0] to latLong[1]

        } else {
            null
        }
    }
}.getOrNull()

// EXIF "2026:08:12 14:03:00" becomes "2026-08-12"
internal fun readDate(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.openInputStream(uri)?.use { stream ->
        ExifInterface(stream)
            .getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
            ?.take(10)
            ?.replace(':', '-')
            ?.takeIf { Regex("[12]\\d{3}-\\d{2}-\\d{2}").matches(it) }
    }
}.getOrNull()
