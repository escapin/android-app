package com.escapin.android.ui.screens.memory

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.escapin.android.R
import com.escapin.android.data.model.Memory
import com.escapin.android.data.model.SampleMemory
import com.escapin.android.ui.screens.friends.components.EmptyText
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** List of my memories, newest first, each row opens the memory page */

@Composable
fun MemoryListScreen(
    memories: List<Memory>,
    onOpen: (Memory) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundWarm)
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.l),
    ) {
        item(key = "header") {
            MemoryListHeader()
            Spacer(Modifier.height(Spacing.m))
        }

        if (memories.isEmpty()) {
            item(key = "empty") { EmptyText(text = stringResource(R.string.memory_empty)) }
        }

        itemsIndexed(memories, key = { _, memory -> memory.id }) { index, memory ->
            if (index > 0) HorizontalDivider(thickness = BorderWidth.thin, color = colors.divider)
            MemoryRow(memory = memory, onClick = { onOpen(memory) })
        }
    }
}

@Composable
private fun MemoryListHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.memory_list_title),
            style = AppTheme.typography.headlineSmall,
            color = AppTheme.colors.ink,
            modifier = Modifier.semantics { heading() },
        )

        Icon(
            painter = painterResource(R.drawable.ic_nav_memories),
            contentDescription = null,
            modifier = Modifier.size(Sizes.headerIcon),
            tint = AppTheme.colors.primary,
        )
    }
}

@Composable
private fun MemoryRow(memory: Memory, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val date = formatMemoryDate(memory.date)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = memory.cover.ifBlank { null },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(Sizes.tripThumbnail)
                .clip(Shapes.small)
                .background(colors.containerWarm),
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Text(
                text = memory.title,
                style = AppTheme.typography.titleMedium,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = if (memory.place.isBlank()) date else stringResource(R.string.memory_list_meta, memory.place, date),
                style = AppTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(Sizes.iconL),
            tint = colors.ink,
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Memories")
@Composable
private fun MemoryListScreenPreview() {
    AppTheme {
        MemoryListScreen(
            memories = listOf(
                SampleMemory,
                SampleMemory.copy(id = "2", title = "Pause café", place = ""),
            ),
            onOpen = {},
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "No memories")
@Composable
private fun MemoryListScreenEmptyPreview() {
    AppTheme {
        MemoryListScreen(memories = emptyList(), onOpen = {})
    }
}
