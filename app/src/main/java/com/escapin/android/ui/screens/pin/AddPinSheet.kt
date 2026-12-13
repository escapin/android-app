package com.escapin.android.ui.screens.pin

import android.content.Context
import android.location.Address
import android.location.Geocoder
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import com.escapin.android.R
import com.escapin.android.data.pin.MAX_PIN_PHOTOS
import com.escapin.android.data.pin.PinDraft
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.core.net.toUri

/** Bottom sheet menu to create a pin from gallery photos, the camera, or a plain note */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPinSheet(
    here: Pair<Double, Double>,
    me: Pair<Double, Double>?,
    onDismiss: () -> Unit,
    onDraft: (PinDraft) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }

    fun finish(photos: List<String>, fallback: Pair<Double, Double>?) {
        scope.launch {
            val gps = withContext(Dispatchers.IO) { photos.firstNotNullOfOrNull { readGps(context,
                it.toUri())
            }}
            val position = gps ?: fallback
            val date = withContext(Dispatchers.IO) { photos.firstNotNullOfOrNull { readDate(context,
                it.toUri())
            }}
            val (lat, lon) = position ?: here
            onDraft(PinDraft(lat, lon, photos, located = position != null, date = date))
        }
    }

    // The document selector deletes the GPS data from photos by default
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) finish(uris.take(MAX_PIN_PHOTOS).map {
            it.toString()
        }, null)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = cameraUri
        if (ok && uri != null) finish(listOf(uri), me)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = AppTheme.colors.backgroundWarm) {
        Column(Modifier
            .navigationBarsPadding()
            .padding(bottom = Spacing.m)) {
            Choice(R.drawable.ic_image, R.string.add_sheet_import) { gallery.launch(arrayOf("image/*")) }
            Choice(R.drawable.ic_camera, R.string.add_sheet_camera) {
                val dir = File(context.cacheDir, "photos").apply { mkdirs() }
                val file = File(dir, "pin_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)

                cameraUri = uri.toString()
                runCatching { camera.launch(uri) } // If there is no photo app
            }
            Choice(R.drawable.ic_map_pin, R.string.add_sheet_note) { onDraft(PinDraft(here.first, here.second)) }
        }
    }
}

@Composable
private fun Choice(icon: Int, label: Int, onClick: () -> Unit) {
    ListItem(
        leadingContent = { Icon(painterResource(icon), null, tint = AppTheme.colors.primary) },
        colors = ListItemDefaults.colors(containerColor = AppTheme.colors.backgroundWarm),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            stringResource(label),
            style = AppTheme.typography.titleMedium
        )
    }
}

private fun readGps(context: Context, uri: Uri): Pair<Double, Double>? = runCatching {
    context.contentResolver.openInputStream(uri)?.use { stream ->
        val latLong = ExifInterface(stream).latLong
        if (latLong != null && (latLong[0] != 0.0 || latLong[1] != 0.0)) {
            latLong[0] to latLong[1]

        } else {
            null
        }
    }
}.getOrNull()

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

// EXIF "2026:08:12 14:03:00" -> "2026-08-12"
private fun readDate(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.openInputStream(uri)?.use { stream ->
        ExifInterface(stream)
            .getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
            ?.take(10)
            ?.replace(':', '-')
            ?.takeIf { Regex("[12]\\d{3}-\\d{2}-\\d{2}").matches(it) }
    }
}.getOrNull()
