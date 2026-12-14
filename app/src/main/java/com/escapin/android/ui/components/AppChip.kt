package com.escapin.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Chip component with filter, info and choice styles */

enum class AppChipVariant {
    Filter,
    Info,
    Choice,
}

@Composable
fun AppChip(
    text: String,
    variant: AppChipVariant,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    dotColor: Color? = null,
) {
    val isSelected = selected && variant != AppChipVariant.Info
    val colors = variant.colors(isSelected)
    val border = colors.border?.let { BorderStroke(BorderWidth.thin, it) }
    val semanticsModifier = modifier.semantics {
        variant.role()?.let { role = it }
        if (variant != AppChipVariant.Info) this.selected = isSelected
    }

    val content: @Composable () -> Unit = {
        ChipContent(
            text = text,
            dotColor = if (variant == AppChipVariant.Filter) {
                if (isSelected) AppTheme.colors.onPrimary else dotColor
            } else {
                null
            },
        )
    }

    if (onClick != null && variant != AppChipVariant.Info) {
        Surface(
            selected = isSelected,
            onClick = onClick,
            modifier = semanticsModifier,
            shape = Shapes.pill,
            color = colors.container,
            contentColor = colors.content,
            border = border,
            content = content,
        )

    } else {
        Surface(
            modifier = semanticsModifier,
            shape = Shapes.pill,
            color = colors.container,
            contentColor = colors.content,
            border = border,
            content = content,
        )
    }
}

@Composable
private fun ChipContent(text: String, dotColor: Color?) {
    Row(
        modifier = Modifier
            .height(Sizes.chip)
            .padding(horizontal = Spacing.m),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(Sizes.chipDot)
                    .background(dotColor, Shapes.circle),
            )
        }

        Text(
            text = text,
            style = AppTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class AppChipColors(
    val container: Color,
    val content: Color,
    val border: Color?,
)

@Composable
private fun AppChipVariant.colors(selected: Boolean): AppChipColors {
    val c = AppTheme.colors
    val unselected = AppChipColors(c.background, c.ink, border = c.border)
    return when (this) {
        AppChipVariant.Filter ->
            if (selected) AppChipColors(c.primary, c.onPrimary, border = null) else unselected
        AppChipVariant.Info ->
            AppChipColors(c.secondaryContainer, c.onSecondaryContainer, border = null)
        AppChipVariant.Choice ->
            if (selected) AppChipColors(c.secondaryContainer, c.onSecondaryContainer, border = null) else unselected
    }
}

private fun AppChipVariant.role(): Role? = when (this) {
    AppChipVariant.Filter -> Role.Checkbox
    AppChipVariant.Choice -> Role.RadioButton
    AppChipVariant.Info -> null
}

@Preview(showBackground = true, name = "Filter")
@Composable
private fun AppChipFilterPreview() {
    AppTheme {
        Column(
            modifier = Modifier.padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            listOf(true, false).forEach { selected ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    AppChip("Mes Pins", AppChipVariant.Filter, selected = selected, onClick = {}, dotColor = AppTheme.colors.pinMine)
                    AppChip("Amis", AppChipVariant.Filter, selected = selected, onClick = {}, dotColor = AppTheme.colors.pinFriends)
                    AppChip("Custom", AppChipVariant.Filter, selected = selected, onClick = {}, dotColor = AppTheme.colors.pinCustom)
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Info")
@Composable
private fun AppChipInfoPreview() {
    AppTheme {
        Row(
            modifier = Modifier.padding(Spacing.m),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            AppChip("12 août 2026", AppChipVariant.Info)
            AppChip("Avec Carine Lecomte", AppChipVariant.Info)
            AppChip("Belgique", AppChipVariant.Info)
            AppChip("+5", AppChipVariant.Info)
        }
    }
}

@Preview(showBackground = true, name = "Choice")
@Composable
private fun AppChipChoicePreview() {
    AppTheme {
        Row(
            modifier = Modifier.padding(Spacing.m),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            AppChip("Amis", AppChipVariant.Choice, selected = true, onClick = {})
            AppChip("Moi seul", AppChipVariant.Choice, onClick = {})
            AppChip("Public", AppChipVariant.Choice, onClick = {})
        }
    }
}
