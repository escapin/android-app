package com.escapin.android.ui.screens.map.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.escapin.android.R
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Elevation
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Small round button used for the map controls */

private val ControlSize = 44.dp
private val ControlShape = RoundedCornerShape(14.dp)

@Composable
fun MapControl(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = AppTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(ControlSize)
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
                this.selected = selected
            },
        shape = ControlShape,
        color = if (selected) colors.primary else colors.surface,
        contentColor = if (selected) colors.onPrimary else colors.ink,
        shadowElevation = Elevation.floating,
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Preview(showBackground = true, name = "Card Modifier")
@Composable
private fun MapControlPreview() {
    AppTheme {
        Column(
            modifier = Modifier.padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            MapControl(
                contentDescription = stringResource(R.string.map_control_3d_on),
                onClick = {},
                selected = true,
            ) {
                Icon(painterResource(R.drawable.ic_3d), contentDescription = null, modifier = Modifier.size(Sizes.iconL))
            }

            MapControl(
                contentDescription = stringResource(R.string.map_control_fit),
                onClick = {}
            ) {
                Icon(painterResource(R.drawable.ic_fit_pins), contentDescription = null, modifier = Modifier.size(Sizes.iconL))
            }

            MapControl(
                contentDescription = stringResource(R.string.map_control_locate),
                onClick = {}
            ) {
                Icon(painterResource(R.drawable.ic_locate), contentDescription = null, modifier = Modifier.size(Sizes.iconL))
            }
        }
    }
}
