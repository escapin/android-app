package com.escapin.android.ui.screens.profile

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.escapin.android.R
import com.escapin.android.data.profile.ProfileError
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.screens.profile.components.ThemeDialog
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing
import com.escapin.android.ui.theme.saveThemeMode
import com.escapin.android.ui.theme.savedThemeMode

/** Profile page wired to the backend: loads, opens the edit page and saves */

@Composable
fun ProfileRoute(
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by rememberSaveable { mutableStateOf(false) }
    var choosingTheme by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current

    // Reloaded on each open since image URLs last 1 hour, but not while editing to keep the input
    LaunchedEffect(viewModel) { if (!editing) viewModel.load() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ProfileEvent.Saved -> editing = false
                ProfileEvent.SessionExpired -> onSessionExpired()
            }
        }
    }

    val profile = state.profile
    val loadError = state.loadError
    val closeEdit = {
        viewModel.clearSaveError()
        editing = false
    }

    when {
        profile == null && loadError != null -> ProfileLoadFailed(
            message = errorMessage(loadError),
            onRetry = viewModel::load,
            modifier = modifier,
        )

        profile == null -> Box(
            modifier = modifier
                .fillMaxSize()
                .background(AppTheme.colors.backgroundWarm),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = AppTheme.colors.primary)
        }

        editing -> {
            BackHandler(onBack = closeEdit)
            ProfileEditScreen(
                profile = profile,
                onSave = viewModel::save,
                onCancel = closeEdit,
                saving = state.saving,
                error = state.saveError?.let { errorMessage(it) },
                modifier = modifier,
            )
        }

        else -> ProfileScreen(
            profile = profile,
            onEdit = { editing = true },
            onSettings = { choosingTheme = true },
            modifier = modifier,
        )
    }

    if (choosingTheme) {
        val current = context.savedThemeMode()
        ThemeDialog(
            selected = current,
            onSelect = { mode ->
                choosingTheme = false
                if (mode != current) {
                    context.saveThemeMode(mode)
                    // The activity restarts to apply it, and stays on the same tab
                    (context as? Activity)?.recreate()
                }
            },
            onDismiss = { choosingTheme = false },
        )
    }
}

/** The first load failed: message and a retry button */
@Composable
private fun ProfileLoadFailed(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.colors.backgroundWarm)
            .padding(Spacing.screen),
        verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            style = AppTheme.typography.bodyMedium,
            color = AppTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        AppButton(text = stringResource(R.string.profile_load_error_retry), onClick = onRetry)
    }
}

@Composable
private fun errorMessage(error: ProfileError): String = stringResource(
    when (error) {
        ProfileError.Network -> R.string.profile_error_network
        ProfileError.Server -> R.string.profile_error_server
        ProfileError.TooManyRequests -> R.string.profile_error_rate_limited
        ProfileError.SessionExpired -> R.string.profile_error_session_expired
        ProfileError.InvalidUsername -> R.string.profile_username_invalid
        ProfileError.UsernameTaken -> R.string.profile_error_username_taken
        ProfileError.InvalidEmail -> R.string.profile_email_invalid
        ProfileError.EmailMaybeTaken -> R.string.profile_error_email_maybe_taken
        ProfileError.ImageUnreadable -> R.string.profile_error_image_unreadable
        ProfileError.ImageTooLarge -> R.string.profile_error_image_too_large
        ProfileError.Unknown -> R.string.profile_error_unknown
    },
)
