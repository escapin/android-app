package com.escapin.android.ui.screens.pin.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.escapin.android.R
import com.escapin.android.data.pin.PinVisibility
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Spacing

/** Choice button for the pin visibility */

@Composable
internal fun RowScope.VisibilityOption(
    value: PinVisibility,
    labelRes: Int,
    selected: PinVisibility,
    onSelect: (PinVisibility) -> Unit,
) {
    val colors = AppTheme.colors
    val isSelected = value == selected
    Surface(
        selected = isSelected,
        onClick = { onSelect(value) },
        modifier = Modifier
            .weight(1f)
            .height(56.dp)
            .semantics { role = Role.RadioButton },
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) colors.secondaryContainer else colors.background,
        contentColor = if (isSelected) colors.onSecondaryContainer else colors.ink,
        border = if (isSelected) null else BorderStroke(BorderWidth.thin, colors.border),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(stringResource(labelRes), style = AppTheme.typography.titleMedium)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun VisibilityOptionPreview() {
    AppTheme {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            VisibilityOption(PinVisibility.Friends, R.string.add_pin_visibility_friends, PinVisibility.Friends) {}
            VisibilityOption(PinVisibility.Private, R.string.add_pin_visibility_private, PinVisibility.Friends) {}
            VisibilityOption(PinVisibility.Public, R.string.add_pin_visibility_public, PinVisibility.Friends) {}
        }
    }
}
