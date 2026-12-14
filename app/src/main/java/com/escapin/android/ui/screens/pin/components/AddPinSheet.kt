package com.escapin.android.ui.screens.pin.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.escapin.android.R
import com.escapin.android.data.pin.MAX_PIN_PHOTOS
import com.escapin.android.data.pin.PinDraft
import com.escapin.android.ui.screens.pin.readDate
import com.escapin.android.ui.screens.pin.readGps
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    // The photo picker strips GPS data, so the document picker is used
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
            .padding(bottom = Spacing.m)
        ) {
            Choice(R.drawable.ic_image, R.string.add_sheet_import) { gallery.launch(arrayOf("image/*")) }

            Choice(R.drawable.ic_camera, R.string.add_sheet_camera) {
                val dir = File(context.cacheDir, "photos").apply { mkdirs() }
                val file = File(dir, "pin_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)

                cameraUri = uri.toString()
                runCatching { camera.launch(uri) } // The device may have no camera app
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

@Preview(showBackground = true)
@Composable
private fun AddPinSheetPreview() {
    AppTheme {
        Column {
            Choice(R.drawable.ic_image, R.string.add_sheet_import) {}
            Choice(R.drawable.ic_camera, R.string.add_sheet_camera) {}
            Choice(R.drawable.ic_map_pin, R.string.add_sheet_note) {}
        }
    }
}
