package com.escapin.android.ui.screens.memory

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.escapin.android.R
import com.escapin.android.data.memory.MemoryError
import com.escapin.android.ui.components.AppButton
import com.escapin.android.ui.theme.AppTheme
import com.escapin.android.ui.theme.Spacing

/** Memories list and memory page wired to the backend, read only until the backend can edit a pin */

@Composable
fun MemoryRoute(
    openMemoryId: String?,
    onOpen: (id: String) -> Unit,
    onBack: () -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MemoryViewModel = viewModel(factory = MemoryViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Reloaded on each open since photo URLs last 1 hour
    LaunchedEffect(viewModel) { viewModel.load() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                MemoryEvent.SessionExpired -> onSessionExpired()
            }
        }
    }

    val memories = state.memories
    val error = state.loadError

    when {
        memories == null && error != null -> MemoryMessage(
            message = errorMessage(error),
            button = stringResource(R.string.memory_load_error_retry),
            onButton = viewModel::load,
            modifier = modifier,
        )

        memories == null -> Box(
            modifier = modifier
                .fillMaxSize()
                .background(AppTheme.colors.backgroundWarm),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = AppTheme.colors.primary)
        }

        openMemoryId == null -> MemoryListScreen(
            memories = memories,
            onOpen = { onOpen(it.id) },
            modifier = modifier,
        )

        else -> {
            val memory = memories.firstOrNull { it.id == openMemoryId }
            if (memory == null) {
                MemoryMessage(
                    message = errorMessage(MemoryError.NotFound),
                    button = stringResource(R.string.memory_back),
                    onButton = onBack,
                    modifier = modifier,
                )
            } else {
                MemoryDetailScreen(
                    memory = memory,
                    onBack = onBack,
                    onToggleFavorite = null, // No backend route yet
                    onEdit = null, // No backend route yet
                    onShare = { shareMemory(context, memory) },
                    modifier = modifier,
                )
            }
        }
    }
}

/** Empty page with a message and an optional button */
@Composable
private fun MemoryMessage(
    message: String,
    modifier: Modifier = Modifier,
    button: String? = null,
    onButton: () -> Unit = {},
) {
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
        if (button != null) AppButton(text = button, onClick = onButton)
    }
}

@Composable
private fun errorMessage(error: MemoryError): String = stringResource(
    when (error) {
        MemoryError.Network -> R.string.profile_error_network
        MemoryError.Server -> R.string.profile_error_server
        MemoryError.TooManyRequests -> R.string.profile_error_rate_limited
        MemoryError.SessionExpired -> R.string.profile_error_session_expired
        MemoryError.NotFound -> R.string.memory_error_not_found
        MemoryError.Unknown -> R.string.profile_error_unknown
    },
)
