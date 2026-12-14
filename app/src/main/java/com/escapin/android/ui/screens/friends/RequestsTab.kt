package com.escapin.android.ui.screens.friends

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.escapin.android.R
import com.escapin.android.data.model.FriendRequest
import com.escapin.android.ui.screens.friends.components.EmptyText
import com.escapin.android.ui.screens.friends.components.RequestCard
import com.escapin.android.ui.screens.friends.components.SectionLabel
import com.escapin.android.ui.theme.Spacing

/** Requests tab as a LazyListScope extension so the header and search stay in place */

internal fun LazyListScope.requestsItems(
    requests: List<FriendRequest>,
    onAdd: (FriendRequest) -> Unit,
    onRemove: (FriendRequest) -> Unit,
    onClick: (FriendRequest) -> Unit = {},
) {
    if (requests.isEmpty()) {
        item { EmptyText(stringResource(R.string.friends_empty_requests)) }
        return
    }

    item { SectionLabel(stringResource(R.string.friends_requests_received), Modifier.padding(bottom = Spacing.s)) }
    items(requests, key = { it.id }) { request ->
        RequestCard(
            request = request,
            declineLabel = stringResource(R.string.friends_request_delete),
            acceptLabel = stringResource(R.string.friends_request_add),
            onDecline = { onRemove(request) },
            onAccept = { onAdd(request) },
            onClick = { onClick(request) },
            modifier = Modifier.padding(bottom = Spacing.s),
        )
    }
}
