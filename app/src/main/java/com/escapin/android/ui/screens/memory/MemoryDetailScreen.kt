package com.escapin.android.ui.screens.memory

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.escapin.android.R
import com.escapin.android.data.model.Memory
import com.escapin.android.data.model.SampleMemory
import com.escapin.android.ui.components.RoundIconButton
import com.escapin.android.ui.screens.memory.components.MemoryActions
import com.escapin.android.ui.screens.memory.components.MemoryGallery
import com.escapin.android.ui.screens.memory.components.MemoryInfo
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Radius
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Memory detail screen: photo, title, place, date, people, description, gallery and buttons */

@Composable
fun MemoryDetailScreen(
    memory: Memory,
    onBack: () -> Unit,
    onToggleFavorite: (() -> Unit)?,
    onEdit: (() -> Unit)?,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    onPhotoClick: (url: String) -> Unit = {},
) {
    val colors = AppTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundWarm)
            .verticalScroll(rememberScrollState()),
    ) {
        AsyncImage(
            model = memory.cover,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(Sizes.memoryCover)
                .background(colors.containerWarm),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Sizes.memoryCover - Radius.l)
                .clip(Shapes.sheet)
                .background(colors.backgroundWarm)
                .padding(horizontal = Spacing.screen, vertical = Spacing.l),
        ) {
            MemoryInfo(memory)

            if (memory.photos.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.m))
                MemoryGallery(photos = memory.photos, onPhotoClick = onPhotoClick)
            }

            Spacer(Modifier.height(Spacing.l))
            MemoryActions(onEdit = onEdit, onShare = onShare)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                // App is edge-to-edge, so buttons must stay below the status bar
                .statusBarsPadding()
                .padding(Spacing.m),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            RoundIconButton(
                icon = R.drawable.ic_chevron_left,
                contentDescription = stringResource(R.string.memory_back),
                onClick = onBack,
                tint = colors.ink,
            )
            if (onToggleFavorite != null) {
                RoundIconButton(
                    icon = if (memory.favorite) R.drawable.ic_heart_filled else R.drawable.ic_heart,
                    contentDescription = stringResource(
                        if (memory.favorite) R.string.memory_favorite_remove else R.string.memory_favorite_add,
                    ),
                    onClick = onToggleFavorite,
                    tint = colors.primary,
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Souvenir")
@Composable
private fun MemoryDetailScreenPreview() {
    AppTheme {
        MemoryDetailScreen(
            memory = SampleMemory,
            onBack = {},
            onToggleFavorite = {},
            onEdit = {},
            onShare = {},
        )
    }
}

@Preview(showBackground = true, name = "Read only, with no place or description")
@Composable
private fun MemoryDetailScreenReadOnlyPreview() {
    AppTheme {
        MemoryDetailScreen(
            memory = SampleMemory.copy(place = "", description = ""),
            onBack = {},
            onToggleFavorite = null,
            onEdit = null,
            onShare = {},
        )
    }
}

@Preview(showBackground = true, name = "Not a favourite, with no photos or friends")
@Composable
private fun MemoryDetailScreenMinimalPreview() {
    AppTheme {
        MemoryDetailScreen(
            memory = SampleMemory.copy(favorite = false, photos = emptyList(), withWho = emptyList()),
            onBack = {},
            onToggleFavorite = {},
            onEdit = {},
            onShare = {},
        )
    }
}
