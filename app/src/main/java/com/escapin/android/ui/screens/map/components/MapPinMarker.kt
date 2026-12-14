package com.escapin.android.ui.screens.map.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.escapin.android.R
import com.escapin.android.data.map.PinType
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing

/** Pin marker drawn on the map, with a larger touch area */

private val PinWidth = 28.dp
private val PinHeight = 38.dp

private val TouchWidth = 44.dp
private val TouchHeight = 52.dp
private const val SelectedScale = 1.3f

@Composable
fun PinType.pinColor(): Color = when (this) {
    PinType.Mine -> AppTheme.colors.pinMine
    PinType.Friends -> AppTheme.colors.pinFriends
    PinType.Custom -> AppTheme.colors.pinCustom
}

@Composable
fun MapPinMarker(
    type: PinType,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) SelectedScale else 1f,
        label = "pinScale",
    )

    Box(
        modifier = modifier
            .size(TouchWidth, TouchHeight)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .size(PinWidth, PinHeight)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0.5f, 1f)
                },
        ) {
            Image(
                painter = painterResource(type.pinDrawable()),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@DrawableRes
private fun PinType.pinDrawable(): Int = when (this) {
    PinType.Mine -> R.drawable.ic_pin_mine
    PinType.Friends -> R.drawable.ic_pin_friends
    PinType.Custom -> R.drawable.ic_pin_custom
}

@Preview(showBackground = true, name = "Pins")
@Composable
private fun MapPinMarkerPreview() {
    AppTheme {
        Row(
            modifier = Modifier.padding(Spacing.m),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            PinType.entries.forEach { type ->
                MapPinMarker(type = type, description = type.name, selected = false, onClick = {})
            }
            MapPinMarker(type = PinType.Mine, description = PinType.Mine.name, selected = true, onClick = {})
        }
    }
}
