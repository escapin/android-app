package com.escapin.android.ui.screens.memory.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.escapin.android.R
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.theme.Spacing

/** Edit, favorite and share buttons of a memory */

@Composable
internal fun MemoryActions(onEdit: (() -> Unit)?, onShare: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        if (onEdit != null) {
            AppButton(
                text = stringResource(R.string.memory_edit),
                onClick = onEdit,
                variant = AppButtonVariant.Secondary,
                leadingIcon = painterResource(R.drawable.ic_pencil),
                modifier = Modifier.weight(1f),
            )
        }
        AppButton(
            text = stringResource(R.string.memory_share),
            onClick = onShare,
            variant = AppButtonVariant.Primary,
            leadingIcon = painterResource(R.drawable.ic_share),
            modifier = Modifier.weight(1f),
        )
    }
}
