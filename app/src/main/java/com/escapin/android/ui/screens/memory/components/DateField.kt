package com.escapin.android.ui.screens.memory.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.escapin.android.R
import com.escapin.android.ui.components.AppTextField
import com.escapin.android.ui.screens.memory.formatMemoryDate
import com.escapin.android.ui.screens.memory.isoDateToMillis
import com.escapin.android.ui.screens.memory.millisToIsoDate
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Date field that opens a date picker */

@Composable
internal fun DateField(isoDate: String, onClick: () -> Unit) {
    Box {
        AppTextField(
            value = formatMemoryDate(isoDate),
            onValueChange = {},
            label = stringResource(R.string.memory_field_date),
        )

        // Transparent layer on top catches the click so the keyboard never opens
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(Shapes.medium)
                .clickable(role = Role.Button, onClick = onClick),
        )

        Icon(
            painter = painterResource(R.drawable.ic_calendar),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = Spacing.m)
                .size(Sizes.iconM),
            tint = AppTheme.colors.textSecondary,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MemoryDatePicker(
    isoDate: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = isoDateToMillis(isoDate))

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) onConfirm(millisToIsoDate(millis)) else onDismiss()
                },
            ) {
                Text(stringResource(R.string.date_picker_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.memory_cancel))
            }
        },
    ) {
        DatePicker(state = state)
    }
}
