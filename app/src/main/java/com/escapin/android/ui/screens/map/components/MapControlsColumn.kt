package com.escapin.android.ui.screens.map.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.escapin.android.R
import com.escapin.android.ui.components.AppFab
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Camera buttons on the right side of the map and the add pin button */

@Composable
internal fun MapControlsColumn(
    isRotated: Boolean,
    bearing: () -> Float,
    is3d: Boolean,
    onResetNorth: () -> Unit,
    onToggle3d: () -> Unit,
    onFitAllPins: () -> Unit,
    onLocate: () -> Unit,
    onAddPin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        AnimatedVisibility(
            visible = isRotated,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
        ) {
            MapControl(
                contentDescription = stringResource(R.string.map_control_north),
                onClick = onResetNorth,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_compass),
                    contentDescription = null,
                    modifier = Modifier
                        .size(Sizes.iconL)
                        .graphicsLayer { rotationZ = -bearing() },
                )
            }
        }

        MapControl(
            contentDescription = stringResource(if (is3d) R.string.map_control_3d_off else R.string.map_control_3d_on),
            onClick = onToggle3d,
            selected = is3d,
        ) {
            ControlIcon(R.drawable.ic_3d)
        }

        MapControl(contentDescription = stringResource(R.string.map_control_fit), onClick = onFitAllPins) {
            ControlIcon(R.drawable.ic_fit_pins)
        }

        MapControl(contentDescription = stringResource(R.string.map_control_locate), onClick = onLocate) {
            ControlIcon(R.drawable.ic_locate)
        }

        Spacer(Modifier.height(Spacing.xs))

        AppFab(
            icon = painterResource(R.drawable.ic_add),
            contentDescription = stringResource(R.string.map_add_pin),
            onClick = onAddPin,
        )
    }
}

@Composable
private fun ControlIcon(icon: Int) {
    Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(Sizes.iconL))
}
