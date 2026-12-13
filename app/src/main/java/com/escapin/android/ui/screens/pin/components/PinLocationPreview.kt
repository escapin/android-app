package com.escapin.android.ui.screens.pin.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.escapin.android.R
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Radius
import com.escapin.android.ui.theme.Spacing
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.Position

private const val MAP_STYLE_ASSET = "map_style.json" // Same style as MapScreen
private const val PREVIEW_ZOOM = 14.0
private val PreviewHeight = 150.dp
private val PreviewShape = RoundedCornerShape(Radius.l)
private val PinWidth = 28.dp
private val PinHeight = 38.dp

/** Small map for pin location */
@Composable
internal fun PinLocationPreview(
    latitude: Double,
    longitude: Double,
    onMove: () -> Unit,
) {
    val colors = AppTheme.colors
    if (LocalInspectionMode.current) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PreviewHeight)
                .clip(PreviewShape)
                .background(colors.containerWarm),
        )
        return
    }
    val context = LocalContext.current
    val styleJson = remember {
        context.assets.open(MAP_STYLE_ASSET).bufferedReader().use { it.readText() }
    }
    val mapState = rememberMapState(
        baseStyle = BaseStyle.Json(styleJson),
        initialCameraPosition = CameraPosition(
            center = Position(longitude = longitude, latitude = latitude),
            zoom = PREVIEW_ZOOM,
        ),
    ) {}

    // The following is a research position
    LaunchedEffect(latitude, longitude) {
        mapState.animateCamera(CameraUpdate(center = Position(longitude = longitude, latitude = latitude)))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(PreviewHeight)
            .clip(PreviewShape)
            .border(BorderWidth.thin, colors.borderWarm, PreviewShape),
    ) {
        MaplibreMap(
            modifier = Modifier.fillMaxSize(),
            state = mapState,
            overlay = {},
        )

        Box(Modifier.fillMaxSize().clickable(onClick = onMove))
        MapCredit(Modifier.align(Alignment.BottomStart))

        Image(
            painter = painterResource(R.drawable.ic_pin_mine),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = -(PinHeight / 2))
                .size(PinWidth, PinHeight),
        )

        AppButton(
            text = stringResource(R.string.add_pin_move),
            onClick = onMove,
            modifier = Modifier.align(Alignment.BottomEnd).padding(Spacing.m),
            variant = AppButtonVariant.White,
        )
    }
}
