package com.escapin.android.ui.screens.pin.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.escapin.android.R
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.screens.pin.PlaceSearchField
import com.escapin.android.ui.screens.pin.PlaceSuggestion
import com.escapin.android.ui.screens.pin.samePlace
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing
import kotlinx.coroutines.launch
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.Position


/** Full-screen map for placing the pin */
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

        Box(Modifier
            .fillMaxSize()
            .background(AppTheme.colors.backgroundWarm)) {
            MaplibreMap(modifier = Modifier.fillMaxSize(), state = mapState, overlay = {})

            // The edge of the pin is in the centre of the map
            androidx.compose.foundation.Image(
                painterResource(R.drawable.ic_pin_mine),
                null,
                Modifier
                    .align(Alignment.Center)
                    .offset(y = (-19).dp)
                    .size(28.dp, 38.dp),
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

            Column(Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()) {
                MapCredit()
                AppButton(
                    text = stringResource(R.string.add_pin_move_confirm),
                    onClick = {
                        val c = mapState.cameraPosition.center
                        onConfirm(c.latitude, c.longitude, picked?.takeIf { samePlace(c.latitude, c.longitude, it) })
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.m),
                    size = AppButtonSize.L,
                )
            }
        }
    }
}
