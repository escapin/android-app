package com.escapin.android.ui.screens.friends

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.escapin.android.EscapinApp
import com.escapin.android.R
import com.escapin.android.data.friends.FriendsError
import com.escapin.android.data.friends.FriendsRepository
import com.escapin.android.data.friends.FriendsResult
import com.escapin.android.data.friends.SearchQuery
import com.escapin.android.data.friends.SearchResult
import com.escapin.android.data.friends.SendRequestResult
import com.escapin.android.data.friends.searchQuery
import com.escapin.android.data.model.Friend
import com.escapin.android.data.model.FriendRequest
import com.escapin.android.data.model.UserFound
import com.escapin.android.data.model.toFriend
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

/** State and logic of the friends page */

/** Friends page state, inProgress holds the ids with a running action */
data class FriendsUiState(
    val loading: Boolean = false,
    val loaded: Boolean = false,
    val friends: List<Friend> = emptyList(),
    val requests: List<FriendRequest> = emptyList(),
    val loadError: FriendsError? = null,
    val search: SearchState = SearchState.Inactive,
    val requestsSent: Set<String> = emptySet(),
    val inProgress: Set<String> = emptySet(),
)

sealed interface FriendsEvent {
    /** Short Toast message with an optional username */
    data class Message(@StringRes val text: Int, val username: String? = null) : FriendsEvent

    /** The backend refuses the session, the user must sign in again */
    data object SessionExpired : FriendsEvent
}

class FriendsViewModel(private val repository: FriendsRepository) : ViewModel() {
    private val _state = MutableStateFlow(FriendsUiState())
    val state: StateFlow<FriendsUiState> = _state.asStateFlow()

    private val _events = Channel<FriendsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var searchJob: Job? = null
    private var lastLoadAt = 0L

    /** Loads friends and requests, skipped on open if the list is less than a minute old (60 calls per min) */
    fun load(force: Boolean = true) {
        val s = _state.value
        if (s.loading) return
        if (!force && s.loaded && System.currentTimeMillis() - lastLoadAt < RELOAD_MIN) return
        _state.update { it.copy(loading = true, loadError = null) }

        viewModelScope.launch {
            // Lists of the last connection right away, also shown offline
            if (!_state.value.loaded) {
                repository.cachedLists()?.let { cached ->
                    _state.update { it.copy(loaded = true, friends = cached.friends, requests = cached.requests) }
                }
            }

            when (val result = repository.load()) {
                is FriendsResult.Success -> {
                    lastLoadAt = System.currentTimeMillis()
                    _state.update {
                        it.copy(loading = false, loaded = true, friends = result.friends, requests = result.requests)
                    }
                }
                is FriendsResult.Failed -> {
                    _state.update { it.copy(loading = false, loadError = result.error) }
                    when {
                        result.error == FriendsError.SessionExpired -> sessionExpired()
                        // Offline with lists shown: the offline banner already says it
                        result.error == FriendsError.Network && _state.value.loaded -> Unit
                        // Lists already shown: keep them and only show a message
                        _state.value.loaded -> message(errorMessage(result.error))
                    }
                }
            }
        }
    }

    /** Called on each key stroke, the search starts 350 ms after the last one */
    fun onSearchChange(input: String) {
        searchJob?.cancel()
        val query = searchQuery(input)
        _state.update {
            it.copy(
                search = when (query) {
                    SearchQuery.Empty -> SearchState.Inactive
                    SearchQuery.TooShort -> SearchState.TooShort
                    SearchQuery.Invalid -> SearchState.Invalid
                    is SearchQuery.Valid -> SearchState.Loading(query.text)
                },
            )
        }
        if (query !is SearchQuery.Valid) return

        searchJob = viewModelScope.launch {
            delay(SEARCH_DELAY)
            val newState = when (val result = repository.runSearch(query.text)) {
                is SearchResult.Success -> SearchState.Results(query.text, result.users)
                is SearchResult.Failed -> {
                    if (result.error == FriendsError.SessionExpired) return@launch sessionExpired()
                    SearchState.Error(query.text, result.error)
                }
            }
            _state.update { it.copy(search = newState) }
        }
    }

    /** Send key or plus button: adds the person with exactly this username */
    fun addByUsername(username: String) {
        val key = "pseudo:${username.lowercase()}"
        if (key in _state.value.inProgress) return
        val s = _state.value

        // Already known: no backend call needed
        s.friends.firstOrNull { it.username.equals(username, ignoreCase = true) }?.let {
            message(R.string.friends_already_friends, it.username)
            return
        }
        s.requests.firstOrNull { it.username.equals(username, ignoreCase = true) }?.let {
            accept(it)
            return
        }
        val found = (s.search as? SearchState.Results)?.users
            ?.firstOrNull { it.username.equals(username, ignoreCase = true) }
        if (found != null) {
            sendRequest(found)
            return
        }

        start(key)
        viewModelScope.launch {
            val (user, result) = repository.addByUsername(username)
            finish(key)
            afterSend(user?.id, user?.username ?: username, result)
        }
    }

    /** Add button on a search result */
    fun sendRequest(user: UserFound) {
        if (user.id in _state.value.inProgress) return
        start(user.id)
        viewModelScope.launch {
            val result = repository.sendRequest(user.id)
            finish(user.id)
            afterSend(user.id, user.username, result)
        }
    }

    private suspend fun afterSend(id: String?, username: String, result: SendRequestResult) {
        when (result) {
            SendRequestResult.Sent -> {
                if (id != null) _state.update { it.copy(requestsSent = it.requestsSent + id) }
                message(R.string.friends_request_sent, username)
            }
            SendRequestResult.AlreadySent -> {
                if (id != null) _state.update { it.copy(requestsSent = it.requestsSent + id) }
                message(R.string.friends_request_already_sent, username)
            }
            SendRequestResult.BecameFriends -> {
                message(R.string.friends_now_friends, username)
                load()
            }
            SendRequestResult.AlreadyFriends -> {
                message(R.string.friends_already_friends, username)
                load()
            }
            SendRequestResult.UnknownUsername -> message(R.string.friends_error_unknown_username, username)
            is SendRequestResult.Failed -> actionError(result.error)
        }
    }

    fun accept(request: FriendRequest) = action(request.id, call = { repository.accept(request.id) }) {
        it.copy(
            requests = it.requests.filterNot { d -> d.id == request.id },
            friends = it.friends.filterNot { a -> a.id == request.id } + request.toFriend(),
        )
    }

    fun decline(request: FriendRequest) = action(request.id, call = { repository.decline(request.id) }) {
        it.copy(requests = it.requests.filterNot { d -> d.id == request.id })
    }

    fun remove(friend: Friend) = action(friend.id, call = { repository.remove(friend.id) }) {
        it.copy(friends = it.friends.filterNot { a -> a.id == friend.id }, requestsSent = it.requestsSent - friend.id)
    }

    /** Calls the backend then updates the list, reloads on 404 since it was handled elsewhere */
    private fun action(id: String, call: suspend () -> FriendsError?, apply: (FriendsUiState) -> FriendsUiState) {
        if (id in _state.value.inProgress) return
        start(id)
        viewModelScope.launch {
            val error = call()
            finish(id)
            when (error) {
                null -> {
                    val updated = _state.updateAndGet(apply)
                    repository.saveLists(updated.friends, updated.requests)
                }
                FriendsError.NotFound -> {
                    message(R.string.friends_error_gone)
                    load()
                }
                else -> actionError(error)
            }
        }
    }

    private suspend fun actionError(error: FriendsError) {
        if (error == FriendsError.SessionExpired) sessionExpired() else message(errorMessage(error))
    }

    private fun start(id: String) = _state.update { it.copy(inProgress = it.inProgress + id) }

    private fun finish(id: String) = _state.update { it.copy(inProgress = it.inProgress - id) }

    private fun message(@StringRes text: Int, username: String? = null) {
        _events.trySend(FriendsEvent.Message(text, username))
    }

    /** Clears the lists so another account never sees them, then tells the screen */
    private suspend fun sessionExpired() {
        _state.value = FriendsUiState()
        _events.send(FriendsEvent.SessionExpired)
    }

    companion object {
        private const val SEARCH_DELAY = 350L
        private const val RELOAD_MIN = 60_000L

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as EscapinApp
                FriendsViewModel(app.friendsRepository)
            }
        }
    }
}

/** Message of each error, shared by the friends page and the friend profile */
@StringRes
internal fun errorMessage(error: FriendsError): Int = when (error) {
    FriendsError.Network -> R.string.profile_error_network
    FriendsError.Server -> R.string.profile_error_server
    FriendsError.TooManyRequests -> R.string.friends_error_rate_limited
    FriendsError.SessionExpired -> R.string.profile_error_session_expired
    FriendsError.NotFound -> R.string.friends_error_gone
    FriendsError.Unknown -> R.string.profile_error_unknown
}
