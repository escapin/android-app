package com.escapin.android.ui.screens.friends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.escapin.android.EscapinApp
import com.escapin.android.data.friends.FriendsError
import com.escapin.android.data.friends.FriendsRepository
import com.escapin.android.data.friends.PublicProfileResult
import com.escapin.android.data.model.PublicProfile
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** State and logic of a friend profile */

/** Friend profile state, profile is first the cached preview then the full profile, null while unknown */
data class FriendProfileUiState(
    val loading: Boolean = false,
    val profile: PublicProfile? = null,
    val full: Boolean = false,
    val error: FriendsError? = null,
)

sealed interface FriendProfileEvent {
    /** The backend refuses the session, the user must sign in again */
    data object SessionExpired : FriendProfileEvent
}

class FriendProfileViewModel(
    private val repository: FriendsRepository,
    private val username: String,
) : ViewModel() {
    private val _state = MutableStateFlow(FriendProfileUiState(profile = repository.cached(username)))
    val state: StateFlow<FriendProfileUiState> = _state.asStateFlow()

    private val _events = Channel<FriendProfileEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /** Loads the public profile, cached 30 min, on open and on retry */
    fun load() {
        if (_state.value.loading || _state.value.full) return
        _state.update { it.copy(loading = true, error = null) }

        viewModelScope.launch {
            when (val result = repository.publicProfile(username)) {
                is PublicProfileResult.Success -> _state.update {
                    it.copy(loading = false, profile = result.profile, full = true)
                }
                is PublicProfileResult.Failed -> {
                    _state.update { it.copy(loading = false, error = result.error) }
                    if (result.error == FriendsError.SessionExpired) {
                        _state.value = FriendProfileUiState()
                        _events.send(FriendProfileEvent.SessionExpired)
                    }
                }
            }
        }
    }

    companion object {
        /** One ViewModel per username, use it with viewModel(key, factory) */
        fun factory(username: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as EscapinApp
                FriendProfileViewModel(app.friendsRepository, username)
            }
        }
    }
}
