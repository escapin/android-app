package com.escapin.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing

/** Checkbox with a label */

@Composable
fun AppCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    labelSize: TextStyle = AppTheme.typography.labelMedium,
) {
    val colors = AppTheme.colors

    Row(
        modifier = modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        ),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = CheckboxDefaults.colors(
                checkedColor = colors.primary,
                uncheckedColor = colors.border,
                checkmarkColor = colors.onPrimary,
                disabledCheckedColor = colors.disabled,
                disabledUncheckedColor = colors.disabled,
            ),
        )

        Text(
            text = label,
            style = labelSize,
            color = if (enabled) colors.ink else colors.onDisabled,
        )
    }
}

@Preview(showBackground = true, name = "Checkbox")
@Composable
private fun AppCheckboxPreview() {
    AppTheme {
        Column(
            modifier = Modifier.padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            val label = stringResource(R.string.sign_up_terms)
            AppCheckbox(checked = true, onCheckedChange = {}, label = label)
            AppCheckbox(checked = false, onCheckedChange = {}, label = label)
            AppCheckbox(checked = true, onCheckedChange = {}, label = label, enabled = false)
        }
    }
}
