package com.escapin.android.ui.screens.friends.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import coil3.compose.rememberAsyncImagePainter

import com.escapin.android.R
import com.escapin.android.data.model.Friend
import com.escapin.android.data.model.SampleFriends
import com.escapin.android.data.model.FriendRequest
import com.escapin.android.data.model.SampleRequests
import com.escapin.android.ui.components.AppAvatar
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Shapes
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing
import com.escapin.android.ui.screens.friends.TimeSince
import com.escapin.android.ui.screens.friends.timeSince

/** Shared pieces of the friends tabs: request card, friend row, avatar and labels */

/** Button labels depend on the tab, so they are passed in */
@Composable
internal fun RequestCard(
    request: FriendRequest,
    declineLabel: String,
    acceptLabel: String,
    onDecline: () -> Unit,
    onAccept: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val mutualFriends = request.mutualFriends

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface, Shapes.medium)
            .border(BorderWidth.thin, colors.borderWarm, Shapes.medium)
            .padding(Spacing.m),
    ) {
        Row(
            modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FriendAvatar(name = request.name, seed = request.id, url = request.avatar)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = request.name,
                    style = AppTheme.typography.titleMedium,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = if (mutualFriends != null) {
                        stringResource(R.string.friends_mutual_friends, "@${request.username}", mutualFriends)
                    } else {
                        "@${request.username}"
                    },
                    style = AppTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(Spacing.l))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            AppButton(
                text = declineLabel,
                onClick = onDecline,
                variant = AppButtonVariant.Secondary,
                size = AppButtonSize.S,
                modifier = Modifier.width(Sizes.cardButton),
            )

            AppButton(
                text = acceptLabel,
                onClick = onAccept,
                size = AppButtonSize.S,
                modifier = Modifier.width(Sizes.cardButton),
            )
        }
    }
}

/** The trash icon only calls onRemove, the screen asks for confirmation */
@Composable
internal fun FriendRow(
    friend: Friend,
    now: Long,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val activity = friend.activity
    val subtitle = if (activity != null) {
        stringResource(
            R.string.friends_activity,
            stringResource(R.string.friends_activity_pinned, activity.text),
            timeSinceText(timeSince(activity.time, now)),
        )
    } else {
        "@${friend.username}"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.s + Spacing.xs), // 12dp, gives 72dp rows like the mockup
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FriendAvatar(name = friend.name, seed = friend.id, url = friend.avatar)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = friend.name,
                style = AppTheme.typography.titleMedium,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = subtitle,
                style = AppTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        val photo = activity?.photo
        if (photo != null){
            AsyncImage(
                model = photo,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(Sizes.friendThumbnail)
                    .clip(Shapes.medium)
                    .background(colors.containerWarm),
            )
        }

        // IconButton gives a 48dp touch area even with a 20dp icon
        IconButton(onClick = onRemove) {
            Icon(
                painter = painterResource(R.drawable.ic_trash),
                contentDescription = stringResource(R.string.friends_remove, friend.name),
                modifier = Modifier.size(Sizes.iconM),
                tint = colors.textSecondary,
            )
        }
    }
}

/** Row avatar: the photo when [url] is set, otherwise the initials of [name] */
@Composable
internal fun FriendAvatar(name: String, seed: String, url: String?, modifier: Modifier = Modifier) {
    // Plain if, so the painter is null when there is no photo
    val photo = if (url != null) rememberAsyncImagePainter(url) else null
    AppAvatar(name = name, seed = seed, image = photo, modifier = modifier)
}

@Composable
internal fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = AppTheme.typography.labelLarge,
        color = AppTheme.colors.textSecondary,
        modifier = modifier,
    )
}

@Composable
internal fun EmptyText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = AppTheme.typography.bodyMedium,
        color = AppTheme.colors.textSecondary,
        modifier = modifier.padding(vertical = Spacing.l),
    )
}

@Composable
private fun timeSinceText(a: TimeSince): String = when (a.period) {
    TimeSince.Period.Now -> stringResource(R.string.time_now)
    TimeSince.Period.Minutes -> stringResource(R.string.time_minutes, a.value)
    TimeSince.Period.Hours -> stringResource(R.string.time_hours, a.value)
    TimeSince.Period.Yesterday -> stringResource(R.string.time_yesterday)
    TimeSince.Period.Days -> stringResource(R.string.time_days, a.value)
    TimeSince.Period.Weeks -> stringResource(R.string.time_weeks, a.value)
}

@Preview(showBackground = true, name = "Demande Card")
@Composable
private fun RequestCardPreview() {
    AppTheme {
        RequestCard(
            request = SampleRequests.first(),
            declineLabel = "Refuser",
            acceptLabel = "Accepter",
            onDecline = {},
            onAccept = {},
            modifier = Modifier.padding(Spacing.m),
        )
    }
}

@Preview(showBackground = true, name = "Ami Row")
@Composable
private fun FriendRowPreview() {
    AppTheme {
        Column(Modifier.padding(horizontal = Spacing.m)) {
            SampleFriends.forEach { friend ->
                FriendRow(friend = friend, now = System.currentTimeMillis(), onClick = {}, onRemove = {})
            }
        }
    }
}
