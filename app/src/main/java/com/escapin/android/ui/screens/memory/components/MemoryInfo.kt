package com.escapin.android.ui.screens.memory.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.escapin.android.R
import com.escapin.android.data.model.Memory
import com.escapin.android.ui.components.AppChip
import com.escapin.android.ui.components.AppChipVariant
import com.escapin.android.ui.screens.memory.formatMemoryDate
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Title, place, date, people and description of a memory */

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MemoryInfo(memory: Memory) {
    val colors = AppTheme.colors
    val typography = AppTheme.typography

    Column {
        Text(
            text = memory.title,
            style = typography.headlineSmall,
            color = colors.ink,
        )

        // Place is optional, so no empty row with only the icon
        if (memory.place.isNotBlank()) {
            Spacer(Modifier.height(Spacing.xs))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_map_pin),
                    contentDescription = null,
                    modifier = Modifier.size(Sizes.iconS),
                    tint = colors.primary,
                )
                Text(
                    text = memory.place,
                    style = typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }

        Spacer(Modifier.height(Spacing.s))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            AppChip(text = formatMemoryDate(memory.date), variant = AppChipVariant.Info)

            if (memory.withWho.isNotEmpty()) {
                AppChip(
                    text = stringResource(R.string.memory_with, memory.withWho.joinToString(", ")),
                    variant = AppChipVariant.Info,
                )
            }
        }

        if (memory.description.isNotBlank()) {
            Spacer(Modifier.height(Spacing.m))

            Text(
                text = memory.description,
                style = typography.bodyMedium,
                color = colors.ink,
            )
        }
    }
}
