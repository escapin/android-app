package com.escapin.android.ui.screens.pin.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.escapin.android.R
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Displays a horizontal row of photos with a delete button and an optional add button */

@Composable
internal fun PhotosRow(
    photos: List<String>,
    canAddMore: Boolean,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
) {
    val colors = AppTheme.colors
    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        items(photos, key = { it }) { uri ->
            Box(modifier = Modifier.size(Sizes.souvenirPhoto)) {
                AsyncImage(
                    model = uri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(Shapes.medium)
                        .background(colors.containerWarm),
                )

                Surface(
                    onClick = { onRemove(uri) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(Spacing.xs)
                        .size(Sizes.avatarXs),
                    shape = Shapes.circle,
                    color = colors.background,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.add_pin_photo_remove),
                            modifier = Modifier.size(Sizes.iconS),
                            tint = colors.ink,
                        )
                    }
                }
            }
        }

        if (canAddMore) {
            item {
                Box(
                    modifier = Modifier
                        .size(Sizes.souvenirPhoto)
                        .clip(Shapes.medium)
                        .border(BorderWidth.focus, colors.accent, Shapes.medium)
                        .clickable(role = Role.Button, onClick = onAdd),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_plus),
                        contentDescription = stringResource(R.string.add_pin_photo_add),
                        modifier = Modifier.size(Sizes.iconL),
                        tint = colors.accent,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PhotosRowPreview() {
    AppTheme {
        PhotosRow(photos = listOf("1", "2"), canAddMore = true, onAdd = {}, onRemove = {})
    }
}
