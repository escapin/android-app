package com.escapin.android.ui.screens.map.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.escapin.android.R
import com.escapin.android.data.map.PinType
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Elevation
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Spacing

private val ClusterSize = 44.dp
private val RingWidth = 3.dp
private const val MAX_DISPLAYED_COUNT = 99

/**
 * Groups of pins on the map
 * @param type common category for grouped pines; `null` if they are in different categories
 */
@Composable
fun MapClusterMarker(
    count: Int,
    type: PinType?,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ringColor = type?.pinColor() ?: AppTheme.colors.primary
    Box(
        modifier = modifier
            .size(ClusterSize)
            .shadow(Elevation.floating, Shapes.circle)
            .background(Color.White, Shapes.circle)
            .border(RingWidth, ringColor, Shapes.circle)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (count > MAX_DISPLAYED_COUNT) {
                stringResource(R.string.map_cluster_count_max, MAX_DISPLAYED_COUNT)
            } else {
                count.toString()
            },
            style = AppTheme.typography.labelLarge,
            color = AppTheme.colors.ink,
        )
    }
}

@Preview(showBackground = true, name = "Pin groups")
@Composable
private fun MapClusterMarkerPreview() {
    AppTheme {
        Row(
            modifier = Modifier.padding(Spacing.m),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            MapClusterMarker(
                count = 3,
                type = PinType.Mine,
                description = pluralStringResource(R.plurals.map_cluster_pins, 3, 3),
                onClick = {},
            )
            MapClusterMarker(
                count = 12,
                type = PinType.Friends,
                description = pluralStringResource(R.plurals.map_cluster_pins, 12, 12),
                onClick = {},
            )
            MapClusterMarker(
                count = 140,
                type = null,
                description = pluralStringResource(R.plurals.map_cluster_pins, 140, 140),
                onClick = {},
            )
        }
    }
}
