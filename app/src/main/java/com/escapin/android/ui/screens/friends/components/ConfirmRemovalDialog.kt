package com.escapin.android.ui.screens.friends.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.escapin.android.R
import com.escapin.android.ui.theme.AppTheme

/** Dialog to confirm removing a friend */

@Composable
internal fun ConfirmRemovalDialog(name: String, onConfirm: () -> Unit, onCancel: () -> Unit) {
    val colors = AppTheme.colors
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.friends_remove_title, name), style = AppTheme.typography.titleLarge) },
        text = { Text(stringResource(R.string.friends_remove_text, name), style = AppTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.friends_remove_confirm), color = colors.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.friends_cancel), color = colors.textSecondary)
            }
        },
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.textSecondary,
    )
}

