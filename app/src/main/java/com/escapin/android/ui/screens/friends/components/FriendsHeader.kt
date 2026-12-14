package com.escapin.android.ui.screens.friends.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.escapin.android.R
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Sizes

/** Title row of the friends page and the add friend button */

@Composable
internal fun FriendsHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.friends_title),
            style = AppTheme.typography.headlineSmall,
            color = AppTheme.colors.ink,
            modifier = Modifier.semantics { heading() },
        )

        Icon(
            painter = painterResource(R.drawable.ic_nav_friends),
            contentDescription = null,
            modifier = Modifier.size(Sizes.headerIcon),
            tint = AppTheme.colors.primary,
        )
    }
}

@Composable
internal fun SendRequestButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.ic_plus),
            contentDescription = stringResource(R.string.friends_search_send),
            modifier = Modifier.size(Sizes.iconM),
            tint = AppTheme.colors.primary,
        )
    }
}
