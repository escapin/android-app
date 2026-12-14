package com.escapin.android.ui.screens.friends

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.data.friends.FriendsError
import com.escapin.android.data.model.Friend
import com.escapin.android.data.model.FriendRequest
import com.escapin.android.data.model.SampleFriends
import com.escapin.android.data.model.SampleRequests
import com.escapin.android.data.model.UserFound
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonSize
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.screens.friends.components.EmptyText
import com.escapin.android.ui.screens.friends.components.FriendAvatar
import com.escapin.android.ui.screens.friends.components.SectionLabel
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Sizes
import com.escapin.android.ui.theme.Spacing

/** Username search results shown on the friends page */

/** What the username search shows under the bar */
sealed interface SearchState {
    /** Nothing typed: the page shows the tabs */
    data object Inactive : SearchState

    data object TooShort : SearchState
    data object Invalid : SearchState
    data class Loading(val query: String) : SearchState
    data class Results(val query: String, val users: List<UserFound>) : SearchState
    data class Error(val query: String, val error: FriendsError) : SearchState
}

/** Link between me and a found user, picks the button of the row */
enum class UserStatus { None, RequestSent, RequestReceived, Friend }

/** Search results shown instead of the tabs while a username is typed */
internal fun LazyListScope.searchItems(
    newState: SearchState,
    friends: List<Friend>,
    requests: List<FriendRequest>,
    requestsSent: Set<String>,
    inProgress: Set<String>,
    onAdd: (UserFound) -> Unit,
    onAccept: (FriendRequest) -> Unit,
    onClick: (UserFound) -> Unit,
) {
    when (newState) {
        SearchState.Inactive -> Unit
        SearchState.TooShort -> item { EmptyText(stringResource(R.string.friends_search_too_short)) }
        SearchState.Invalid -> item { EmptyText(stringResource(R.string.friends_search_invalid)) }
        is SearchState.Error -> item { EmptyText(stringResource(errorMessage(newState.error))) }
        is SearchState.Loading -> item {
            Box(Modifier.fillMaxWidth().padding(vertical = Spacing.l), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppTheme.colors.primary, modifier = Modifier.size(Sizes.iconL))
            }
        }
        is SearchState.Results -> {
            if (newState.users.isEmpty()) {
                item { EmptyText(stringResource(R.string.friends_search_empty, newState.query)) }
                return
            }
            item { SectionLabel(stringResource(R.string.friends_search_results)) }
            itemsIndexed(newState.users, key = { _, u -> "recherche-${u.id}" }) { index, user ->
                if (index > 0) HorizontalDivider(thickness = BorderWidth.thin, color = AppTheme.colors.divider)
                val request = requests.firstOrNull { it.id == user.id }
                UserRow(
                    user = user,
                    status = userStatus(user, friends, requests, requestsSent),
                    inProgress = user.id in inProgress,
                    onAdd = { onAdd(user) },
                    onAccept = { request?.let(onAccept) },
                    onClick = { onClick(user) },
                )
            }
        }
    }
}

/** Result row: avatar, name, username and the button for [status] */
@Composable
private fun UserRow(
    user: UserFound,
    status: UserStatus,
    inProgress: Boolean,
    onAdd: () -> Unit,
    onAccept: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.s + Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FriendAvatar(name = user.name, seed = user.id, url = user.avatar)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = user.name,
                style = AppTheme.typography.titleMedium,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "@${user.username}",
                style = AppTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        when (status) {
            UserStatus.None -> AppButton(
                text = stringResource(R.string.friends_request_add),
                onClick = onAdd,
                size = AppButtonSize.S,
                loading = inProgress,
            )
            UserStatus.RequestSent -> AppButton(
                text = stringResource(R.string.friends_search_sent),
                onClick = {},
                variant = AppButtonVariant.Secondary,
                size = AppButtonSize.S,
                enabled = false,
            )
            UserStatus.RequestReceived -> AppButton(
                text = stringResource(R.string.friends_accept),
                onClick = onAccept,
                size = AppButtonSize.S,
                loading = inProgress,
            )
            UserStatus.Friend -> Text(
                text = stringResource(R.string.friends_search_friend),
                style = AppTheme.typography.labelLarge,
                color = colors.textSecondary,
            )
        }
    }
}

// Pure logic, tested in FriendsTest

internal fun userStatus(
    user: UserFound,
    friends: List<Friend>,
    requests: List<FriendRequest>,
    requestsSent: Set<String>,
): UserStatus = when {
    friends.any { it.id == user.id } -> UserStatus.Friend
    requests.any { it.id == user.id } -> UserStatus.RequestReceived
    user.id in requestsSent -> UserStatus.RequestSent
    else -> UserStatus.None
}

@Preview(showBackground = true, name = "Amis — recherche")
@Composable
private fun SearchRowPreview() {
    val foundUsers = listOf(
        UserFound(id = "lina", name = "Lina", username = "lina.b"),
        UserFound(id = "jules", name = "Jules Martin", username = "jules.surf"),
        UserFound(id = "lise", name = "Lise", username = "lise.v"),
        UserFound(id = "liam", name = "liam.r", username = "liam.r"),
    )
    AppTheme {
        FriendsScreen(
            friends = SampleFriends,
            requests = SampleRequests,
            onAddFriend = {},
            onAcceptRequest = {},
            onDeclineRequest = {},
            onRemoveFriend = {},
            searchState = SearchState.Results("li", foundUsers),
            requestsSent = setOf("lise"),
        )
    }
}
