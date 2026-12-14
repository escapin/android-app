package com.escapin.android.ui.screens.map.components

import coil3.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.escapin.android.R
import com.escapin.android.data.map.FakePins
import com.escapin.android.data.map.MapPin
import com.escapin.android.ui.components.AppAvatar
import com.escapin.android.ui.components.AppAvatarSize
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Elevation
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing
import androidx.compose.ui.platform.LocalResources

/** Card that shows a short preview of the selected pin */

private val CardShape = RoundedCornerShape(20.dp)
private val ThumbnailShape = RoundedCornerShape(12.dp)
private val ThumbnailSize = 96.dp
private val LikeTouchSize = 40.dp

@Composable
fun PinPreviewCard(
    pin: MapPin,
    liked: Boolean,
    onLikeClick: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val colors = AppTheme.colors
    val photos = LocalResources.current
        .getQuantityString(R.plurals.map_pin_photos, pin.photoCount, pin.photoCount)

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = colors.surface,
        contentColor = colors.ink,
        shadowElevation = Elevation.floating,
    ) {
        Row(
            modifier = Modifier.padding(Spacing.s + Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s + Spacing.xs),
        ) {
            // The colored square stays visible while loading or without photo
            Box(
                modifier = Modifier
                    .size(ThumbnailSize)
                    .background(colors.primary, ThumbnailShape),
            ) {
                if (pin.thumbnailUrl != null) {
                    AsyncImage(
                        model = pin.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(ThumbnailShape),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
            ) {
                Text(
                    text = pin.title,
                    style = AppTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = pin.place,
                    style = AppTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = stringResource(R.string.map_pin_meta, photos, pin.timeAgo),
                    style = AppTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    AppAvatar(name = pin.authorName, size = AppAvatarSize.Xs)

                    Text(
                        text = pin.authorName.substringBefore(' '),
                        style = AppTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Box(
                        modifier = Modifier
                            .size(LikeTouchSize)
                            .clickable(role = Role.Button, onClick = onLikeClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_heart),
                            contentDescription = stringResource(
                                if (liked) R.string.map_pin_unlike else R.string.map_pin_like,
                            ),
                            modifier = Modifier.size(Sizes.iconM),
                            tint = if (liked) colors.accent else colors.border,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Pin card")
@Composable
private fun PinPreviewCardPreview() {
    AppTheme {
        Column(
            modifier = Modifier.padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            PinPreviewCard(
                pin = FakePins.all[0],
                liked = true,
                onLikeClick = {}
            )

            PinPreviewCard(
                pin = FakePins.all[1],
                liked = false,
                onLikeClick = {}
            )

            PinPreviewCard(
                pin = FakePins.all[3].copy(title = "Concert incroyable au Rockerill avec toute la bande"),
                liked = false,
                onLikeClick = {},
            )
        }
    }
}
