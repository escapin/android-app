package com.escapin.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Pill shaped switch to choose one option among a few */

private const val SlideDurationMs = 300

@Composable
fun AppSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    badges: List<Int?> = emptyList(),
) {
    if (options.isEmpty()) return

    val colors = AppTheme.colors
    val gap = Spacing.xs
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .height(Sizes.segmentedControl)
            .background(colors.containerWarm, Shapes.pill)
            .border(BorderWidth.thin, colors.borderWarm, Shapes.pill)
            .padding(Spacing.xs)
            .selectableGroup(),
    ) {
        val segmentWidth = (maxWidth - gap * (options.size - 1)) / options.size
        val stepPx = with(density) { (segmentWidth + gap).toPx() }

        val indicatorPosition by animateFloatAsState(
            targetValue = selectedIndex.toFloat(),
            animationSpec = tween(SlideDurationMs, easing = FastOutSlowInEasing),
            label = "segmentIndicator",
        )

        Box(
            modifier = Modifier
                .width(segmentWidth)
                .fillMaxHeight()
                .graphicsLayer { translationX = stepPx * indicatorPosition }
                .background(colors.primary, Shapes.pill),
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            options.forEachIndexed { index, option ->
                val selected = index == selectedIndex
                val content by animateColorAsState(
                    targetValue = if (selected) colors.onPrimary else colors.textSecondary,
                    animationSpec = tween(SlideDurationMs, easing = FastOutSlowInEasing),
                    label = "segmentContent",
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(Shapes.pill)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(index) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.s),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = option,
                            style = AppTheme.typography.labelLarge,
                            color = content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )

                        val count = badges.getOrNull(index)
                        if (count != null && count > 0) CountBadge(count)
                    }
                }
            }
        }
    }
}

@Composable
private fun CountBadge(count: Int) {
    val colors = AppTheme.colors
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = Sizes.badge, minHeight = Sizes.badge)
            .background(colors.accent, Shapes.pill)
            .padding(horizontal = Spacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (count > 99) "99+" else count.toString(),
            style = AppTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = colors.onAccent,
            maxLines = 1,
        )
    }
}

@Preview(showBackground = true, name = "Segmented Control")
@Composable
private fun AppSegmentedControlPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .background(AppTheme.colors.backgroundWarm)
                .padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            listOf(0, 1).forEach { selected ->
                AppSegmentedControl(
                    options = listOf("Connexion", "Inscription"),
                    selectedIndex = selected,
                    onSelect = {},
                    modifier = Modifier.width(260.dp),
                )
            }

            AppSegmentedControl(
                options = listOf("Mes amis · 24", "Demandes"),
                selectedIndex = 0,
                onSelect = {},
                badges = listOf(null, 2),
                modifier = Modifier.width(320.dp),
            )
        }
    }
}
