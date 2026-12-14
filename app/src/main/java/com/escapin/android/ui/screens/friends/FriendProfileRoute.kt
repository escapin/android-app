package com.escapin.android.ui.screens.friends

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.escapin.android.R
import com.escapin.android.data.friends.FriendsError
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.components.AppButtonVariant
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing

/** Friend profile from the backend, shows what the friends list knows while loading */

@Composable
fun FriendProfileRoute(
    username: String,
    onBack: () -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FriendProfileViewModel = viewModel(key = "friend-profile-$username", factory = FriendProfileViewModel.factory(username)),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) { viewModel.load() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                FriendProfileEvent.SessionExpired -> onSessionExpired()
            }
        }
    }

    val profile = state.profile
    val error = state.error

    when {
        profile == null && error != null -> Column(
            modifier = modifier
                .fillMaxSize()
                .background(AppTheme.colors.backgroundWarm)
                .statusBarsPadding()
                .padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(profileMessage(error)),
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            // A missing profile will not come back by retrying, so only Back is offered
            if (error != FriendsError.NotFound) {
                AppButton(text = stringResource(R.string.profile_load_error_retry), onClick = viewModel::load)
            }
            AppButton(
                text = stringResource(R.string.memory_back),
                onClick = onBack,
                variant = AppButtonVariant.Secondary,
            )
        }

        profile == null -> Box(
            modifier = modifier
                .fillMaxSize()
                .background(AppTheme.colors.backgroundWarm),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = AppTheme.colors.primary)
        }

        else -> FriendProfileScreen(
            profile = profile,
            onBack = onBack,
            warning = error?.takeIf { !state.full }?.let { stringResource(profileMessage(it)) },
            onRetry = viewModel::load,
            modifier = modifier,
        )
    }
}

/** Like [errorMessage] with texts for profiles: not found, too many profiles opened */
private fun profileMessage(error: FriendsError): Int = when (error) {
    FriendsError.NotFound -> R.string.friends_profile_not_found
    FriendsError.TooManyRequests -> R.string.friends_profile_rate_limited
    else -> errorMessage(error)
}
