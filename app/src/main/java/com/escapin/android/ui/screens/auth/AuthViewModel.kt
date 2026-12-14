package com.escapin.android.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.escapin.android.EscapinApp
import com.escapin.android.data.auth.AuthRepository
import com.escapin.android.data.auth.SignInError
import com.escapin.android.data.auth.SignInOutcome
import com.escapin.android.data.auth.SignUpError
import com.escapin.android.data.auth.SignUpOutcome
import com.escapin.android.data.auth.SignUpRequest
import com.escapin.android.data.auth.UsernameRules
import com.escapin.android.data.auth.UsernameStatus
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** State and logic for sign-in, sign-up and username check */

data class AuthUiState(
    val usernameStatus: UsernameStatus = UsernameStatus.Idle,
    val signUpLoading: Boolean = false,
    val signUpError: SignUpError? = null,
    val signInLoading: Boolean = false,
    val signInError: SignInError? = null,
)

sealed interface AuthEvent {
    data class SignedUp(val username: String) : AuthEvent
    data object SignedIn : AuthEvent
    data object GithubFailed : AuthEvent
}

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    private val _events = Channel<AuthEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var usernameJob: Job? = null

    fun onUsernameChange(username: String) {
        usernameJob?.cancel()
        _state.update { it.copy(usernameStatus = UsernameStatus.Idle, signUpError = null) }
        if (!UsernameRules.isValid(username)) return

        usernameJob = viewModelScope.launch {
            _state.update { it.copy(usernameStatus = UsernameStatus.Checking) }
            delay(USERNAME_DEBOUNCE_MS.milliseconds)
            val status = repository.checkUsername(username)
            _state.update { it.copy(usernameStatus = status) }
        }
    }

    fun onSignUp(request: SignUpRequest) {
        if (_state.value.signUpLoading) return
        usernameJob?.cancel()
        _state.update { it.copy(signUpLoading = true, signUpError = null) }

        viewModelScope.launch {
            when (val outcome = repository.signUp(request)) {
                is SignUpOutcome.Success -> {
                    _state.update { it.copy(signUpLoading = false) }
                    _events.send(AuthEvent.SignedUp(outcome.user.username))
                }

                is SignUpOutcome.Failure -> _state.update {
                    it.copy(
                        signUpLoading = false,
                        signUpError = outcome.error,
                        usernameStatus = if (outcome.error == SignUpError.UsernameTaken) {
                            UsernameStatus.Taken
                        } else {
                            it.usernameStatus
                        },
                    )
                }
            }
        }
    }

    fun onSignIn(email: String, password: String) {
        if (_state.value.signInLoading) return
        _state.update { it.copy(signInLoading = true, signInError = null) }
        viewModelScope.launch { handleSignIn(repository.signIn(email, password), fromGithub = false) }
    }

    fun onGithubCode(code: String) {
        if (_state.value.signInLoading) return
        _state.update { it.copy(signInLoading = true, signInError = null) }
        viewModelScope.launch { handleSignIn(repository.signInWithGithubCode(code), fromGithub = true) }
    }

    fun onGoogleToken(idToken: String) {
        if (_state.value.signInLoading) return
        _state.update { it.copy(signInLoading = true, signInError = null) }
        viewModelScope.launch { handleSignIn(repository.signInWithGoogleToken(idToken), fromGithub = false) }
    }

    fun onGithubFailed() {
        viewModelScope.launch { _events.send(AuthEvent.GithubFailed) }
    }

    private suspend fun handleSignIn(outcome: SignInOutcome, fromGithub: Boolean) {
        when (outcome) {
            SignInOutcome.Success -> {
                _state.update { it.copy(signInLoading = false) }
                _events.send(AuthEvent.SignedIn)
            }

            is SignInOutcome.Failure -> {
                // GitHub has no form to show the error, so we send an event instead
                _state.update { it.copy(signInLoading = false, signInError = outcome.error.takeUnless { fromGithub }) }
                if (fromGithub) _events.send(AuthEvent.GithubFailed)
            }
        }
    }

    fun clearSignInError() {
        _state.update { it.copy(signInError = null) }
    }

    fun clearSignUpError() {
        _state.update { it.copy(signUpError = null) }
    }

    companion object {
        private const val USERNAME_DEBOUNCE_MS = 400L

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as EscapinApp
                AuthViewModel(app.authRepository)
            }
        }
    }
}
