package com.escapin.android.ui.screens.friends

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.escapin.android.R
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing

/** Friends page wired to the backend, messages are shown as Toasts */

@Composable
fun FriendsRoute(
    onOpenProfile: (username: String) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FriendsViewModel = viewModel(factory = FriendsViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // On each open, unless the list is less than a minute old
    LaunchedEffect(viewModel) { viewModel.load(force = false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is FriendsEvent.Message -> {
                    val text = event.username?.let { context.getString(event.text, it) } ?: context.getString(event.text)
                    Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
                }
                FriendsEvent.SessionExpired -> onSessionExpired()
            }
        }
    }

    // The app is edge to edge: background under the status bar, content below it
    val pageModifier = modifier
        .background(AppTheme.colors.backgroundWarm)
        .systemBarsPadding()
    val error = state.loadError

    when {
        !state.loaded && error != null -> Column(
            modifier = pageModifier
                .fillMaxSize()
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(errorMessage(error)),
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            AppButton(text = stringResource(R.string.profile_load_error_retry), onClick = { viewModel.load() })
        }

        !state.loaded -> Box(modifier = pageModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AppTheme.colors.primary)
        }

        else -> FriendsScreen(
            friends = state.friends,
            requests = state.requests,
            onAddFriend = viewModel::addByUsername,
            onAcceptRequest = viewModel::accept,
            onDeclineRequest = viewModel::decline,
            onRemoveFriend = viewModel::remove,
            onFriendClick = { onOpenProfile(it.username) },
            searchState = state.search,
            onSearchChange = viewModel::onSearchChange,
            requestsSent = state.requestsSent,
            inProgress = state.inProgress,
            onSendRequest = viewModel::sendRequest,
            onUserClick = onOpenProfile,
            modifier = pageModifier,
        )
    }
}
