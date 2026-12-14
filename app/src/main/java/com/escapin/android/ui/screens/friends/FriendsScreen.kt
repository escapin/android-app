package com.escapin.android.ui.screens.friends

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.escapin.android.R
import com.escapin.android.data.model.Friend
import com.escapin.android.data.model.FriendRequest
import com.escapin.android.data.model.SampleFriends
import com.escapin.android.data.model.SampleRequests
import com.escapin.android.data.model.UserFound
import com.escapin.android.ui.components.AppSearchBar
import com.escapin.android.ui.components.AppSegmentedControl
import com.escapin.android.ui.screens.friends.components.ConfirmRemovalDialog
import com.escapin.android.ui.screens.friends.components.EmptyText
import com.escapin.android.ui.screens.friends.components.FriendRow
import com.escapin.android.ui.screens.friends.components.FriendsHeader
import com.escapin.android.ui.screens.friends.components.SectionLabel
import com.escapin.android.ui.screens.friends.components.SendRequestButton
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.BorderWidth
import com.escapin.android.ui.theme.Spacing

/** Friends page with search, tabs, friends list and requests list */

enum class FriendsTab { MyFriends, Requests }

@Composable
fun FriendsScreen(
    friends: List<Friend>,
    requests: List<FriendRequest>,
    onAddFriend: (username: String) -> Unit,
    onAcceptRequest: (FriendRequest) -> Unit,
    onDeclineRequest: (FriendRequest) -> Unit,
    onRemoveFriend: (Friend) -> Unit,
    modifier: Modifier = Modifier,
    initialTab: FriendsTab = FriendsTab.MyFriends,
    onFriendClick: (Friend) -> Unit = {},
    now: Long = System.currentTimeMillis(),
    searchState: SearchState = SearchState.Inactive,
    onSearchChange: (String) -> Unit = {},
    requestsSent: Set<String> = emptySet(),
    inProgress: Set<String> = emptySet(),
    onSendRequest: (UserFound) -> Unit = {},
    onUserClick: (username: String) -> Unit = {},
) {
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    var search by rememberSaveable { mutableStateOf("") }
    // Keep only the id because a String is saveable but a Friend is not
    var idToRemove by rememberSaveable { mutableStateOf<String?>(null) }

    val sendRequest: () -> Unit = {
        val username = normalizeUsername(search)
        if (username.isNotEmpty()) {
            onAddFriend(username)
            search = ""
            onSearchChange("")
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.colors.backgroundWarm)
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.l),
    ) {
        item { FriendsHeader() }
        item {
            Spacer(Modifier.height(Spacing.l))
            AppSearchBar(
                value = search,
                onValueChange = {
                    search = it
                    onSearchChange(it)
                },
                placeholder = stringResource(R.string.friends_search_placeholder),
                onSubmit = sendRequest,
                imeAction = ImeAction.Send,
                trailing = {
                    if (normalizeUsername(search).isNotEmpty()) SendRequestButton(onClick = sendRequest)
                },
            )
        }
        // While a username is typed, its results replace the tabs
        if (searchState != SearchState.Inactive) {
            item { Spacer(Modifier.height(Spacing.m)) }
            searchItems(
                newState = searchState,
                friends = friends,
                requests = requests,
                requestsSent = requestsSent,
                inProgress = inProgress,
                onAdd = onSendRequest,
                onAccept = onAcceptRequest,
                onClick = { onUserClick(it.username) },
            )
            return@LazyColumn
        }

        item {
            Spacer(Modifier.height(Spacing.m))
            AppSegmentedControl(
                options = listOf(
                    stringResource(R.string.friends_tab_friends, friends.size),
                    stringResource(R.string.friends_tab_requests),
                ),
                selectedIndex = tab.ordinal,
                onSelect = { tab = FriendsTab.entries[it] },
                badges = listOf(null, requests.size),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Spacing.m))
        }

        when (tab) {
            FriendsTab.MyFriends -> myFriendsItems(
                friends = sortByActivity(friends),
                now = now,
                onFriendClick = onFriendClick,
                onRemoveFriend = { idToRemove = it.id },
            )
            FriendsTab.Requests -> requestsItems(
                requests = requests,
                onAdd = onAcceptRequest,
                onRemove = onDeclineRequest,
                onClick = { onUserClick(it.username) },
            )
        }
    }

    // If the friend vanished (list reloaded), the dialog closes by itself
    friends.find { it.id == idToRemove }?.let { friend ->
        ConfirmRemovalDialog(
            name = friend.name,
            onConfirm = {
                onRemoveFriend(friend)
                idToRemove = null
            },
            onCancel = { idToRemove = null },
        )
    }
}

private fun LazyListScope.myFriendsItems(
    friends: List<Friend>,
    now: Long,
    onFriendClick: (Friend) -> Unit,
    onRemoveFriend: (Friend) -> Unit,
) {

    if (friends.isEmpty()) {
        item { EmptyText(stringResource(R.string.friends_empty_friends)) }
        return
    }

    item { SectionLabel(stringResource(R.string.friends_recently_active)) }
    // A stable key lets Compose know which row left when a friend is removed
    itemsIndexed(friends, key = { _, friend -> friend.id }) { index, friend ->
        if (index > 0) HorizontalDivider(thickness = BorderWidth.thin, color = AppTheme.colors.divider)
        FriendRow(
            friend = friend,
            now = now,
            onClick = { onFriendClick(friend) },
            onRemove = { onRemoveFriend(friend) },
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Friends - My friends")
@Composable
private fun FriendsScreenPreview() {
    AppTheme {
        FriendsScreen(
            friends = SampleFriends,
            requests = SampleRequests,
            onAddFriend = {},
            onAcceptRequest = {},
            onDeclineRequest = {},
            onRemoveFriend = {},
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Friends - Requests")
@Composable
private fun FriendsScreenRequestsPreview() {
    AppTheme {
        FriendsScreen(
            friends = SampleFriends,
            requests = SampleRequests,
            onAddFriend = {},
            onAcceptRequest = {},
            onDeclineRequest = {},
            onRemoveFriend = {},
            initialTab = FriendsTab.Requests,
        )
    }
}

@Preview(showBackground = true, name = "Friends - empty lists")
@Composable
private fun FriendsScreenEmptyPreview() {
    AppTheme {
        FriendsScreen(
            friends = emptyList(),
            requests = emptyList(),
            onAddFriend = {},
            onAcceptRequest = {},
            onDeclineRequest = {},
            onRemoveFriend = {},
        )
    }
}
