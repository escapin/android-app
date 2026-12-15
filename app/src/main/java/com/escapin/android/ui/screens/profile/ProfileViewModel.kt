package com.escapin.android.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.escapin.android.EscapinApp
import com.escapin.android.data.model.Profile
import com.escapin.android.data.profile.ProfileError
import com.escapin.android.data.profile.ProfileRepository
import com.escapin.android.data.profile.ProfileResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** State and logic of the profile page */

/** Profile page state, profile is null until the first load ends */
data class ProfileUiState(
    val loading: Boolean = false,
    val profile: Profile? = null,
    val loadError: ProfileError? = null,
    val saving: Boolean = false,
    val saveError: ProfileError? = null,
)

sealed interface ProfileEvent {
    /** Changes saved, back to the profile page */
    data object Saved : ProfileEvent

    /** The backend refuses the session, the user must sign in again */
    data object SessionExpired : ProfileEvent
}

class ProfileViewModel(private val repository: ProfileRepository) : ViewModel() {
    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    private val _events = Channel<ProfileEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /** Loads the profile on open, which also refreshes image URLs, and on retry */
    fun load() {
        if (_state.value.loading) return
        _state.update { it.copy(loading = true, loadError = null) }

        viewModelScope.launch {
            // Profile of the last connection right away, also shown offline
            if (_state.value.profile == null) {
                repository.cached()?.let { cached -> _state.update { it.copy(profile = cached) } }
            }

            when (val result = repository.load()) {
                is ProfileResult.Success -> _state.update { it.copy(loading = false, profile = result.profile) }
                is ProfileResult.Failed -> {
                    _state.update { it.copy(loading = false, loadError = result.error) }
                    if (result.error == ProfileError.SessionExpired) sessionExpired()
                }
            }
        }
    }

    fun save(modified: Profile) {
        val current = _state.value.profile ?: return
        if (_state.value.saving) return
        _state.update { it.copy(saving = true, saveError = null) }

        viewModelScope.launch {
            when (val result = repository.save(before = current, after = modified)) {
                is ProfileResult.Success -> {
                    _state.update { it.copy(saving = false, profile = result.profile) }
                    _events.send(ProfileEvent.Saved)
                }
                is ProfileResult.Failed -> {
                    _state.update { it.copy(saving = false, saveError = result.error) }
                    if (result.error == ProfileError.SessionExpired) sessionExpired()
                }
            }
        }
    }

    /** Clears the profile so another account never sees it, then tells the screen */
    private suspend fun sessionExpired() {
        _state.value = ProfileUiState()
        _events.send(ProfileEvent.SessionExpired)
    }

    fun clearSaveError() {
        _state.update { it.copy(saveError = null) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as EscapinApp
                ProfileViewModel(app.profileRepository)
            }
        }
    }
}
