package com.escapin.android

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.escapin.android.data.pin.PinDraft
import com.escapin.android.ui.screens.auth.AuthEvent
import com.escapin.android.ui.screens.auth.AuthScreen
import com.escapin.android.ui.screens.auth.AuthViewModel
import com.escapin.android.ui.screens.friends.FriendProfileRoute
import com.escapin.android.ui.screens.friends.FriendsRoute
import com.escapin.android.ui.screens.map.MapScreen
import com.escapin.android.ui.screens.memory.MemoryRoute
import com.escapin.android.ui.screens.pin.AddPinScreen
import com.escapin.android.ui.screens.pin.PinEvent
import com.escapin.android.ui.screens.pin.PinViewModel
import com.escapin.android.ui.screens.pin.message
import com.escapin.android.ui.screens.profile.ProfileRoute
import com.escapin.android.ui.theme.AppTheme
import kotlinx.coroutines.launch

/** Root of the app: picks the auth screen or the signed-in screens and switches between tabs */

// True opens the map without signing in, only to test screens
private const val SKIP_LOGIN_FOR_TESTING = false

// Same order as the items of the nav bar
private const val TAB_MAP = 0
private const val TAB_MEMORIES = 1
private const val TAB_FRIENDS = 2
private const val TAB_PROFILE = 3

@Composable
fun AppRoot(
    app: EscapinApp,
    authViewModel: AuthViewModel,
    pinViewModel: PinViewModel,
    onGoogleSignIn: suspend () -> Unit,
    onGitHubSignIn: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_LONG).show()

    val authState by authViewModel.state.collectAsStateWithLifecycle()
    val pinState by pinViewModel.state.collectAsStateWithLifecycle()

    var signedIn by rememberSaveable { mutableStateOf(SKIP_LOGIN_FOR_TESTING || app.tokenStore.hasSession()) }
    var tab by rememberSaveable { mutableIntStateOf(TAB_MAP) }
    var addPinAt by rememberSaveable { mutableStateOf<PinDraft?>(null) }
    var openFriend by rememberSaveable { mutableStateOf<String?>(null) }
    val screens = rememberSaveableStateHolder()

    fun signOut() {
        app.tokenStore.clear()
        toast(context.getString(R.string.profile_error_session_expired))
        openFriend = null
        addPinAt = null
        tab = TAB_MAP
        signedIn = false
    }

    // A stored refresh token can be expired, so check it once instead of waiting for the first API call
    LaunchedEffect(signedIn) {
        if (!signedIn || SKIP_LOGIN_FOR_TESTING) return@LaunchedEffect
        app.sessionManager.hasValidAccessToken()
        if (!app.tokenStore.hasSession()) signOut()
    }

    fun closeAddPin() {
        if (pinState.saving) return
        pinViewModel.clearSaveError()
        addPinAt = null
    }

    BackHandler(enabled = addPinAt != null) { closeAddPin() }
    BackHandler(enabled = openFriend != null) { openFriend = null }
    BackHandler(enabled = signedIn && tab != TAB_MAP && openFriend == null) { tab = TAB_MAP }

    LaunchedEffect(pinViewModel) {
        pinViewModel.events.collect { event ->
            when (event) {
                PinEvent.Created -> addPinAt = null
                PinEvent.SessionExpired -> {
                    toast(context.getString(R.string.pin_error_session_expired))
                    pinViewModel.reset()
                    addPinAt = null
                    signedIn = false
                }
                is PinEvent.LoadFailed -> toast(event.error.message(context))
            }
        }
    }

    LaunchedEffect(authViewModel) {
        authViewModel.events.collect { event ->
            when (event) {
                is AuthEvent.SignedUp -> {
                    toast(context.getString(R.string.sign_up_success, event.username))
                    signedIn = true
                }
                AuthEvent.SignedIn -> {
                    toast(context.getString(R.string.sign_in_success))
                    signedIn = true
                }
                AuthEvent.GithubFailed -> toast(context.getString(R.string.auth_github_failed))
            }
        }
    }

    AppTheme {
        if (!signedIn) {
            AuthScreen(
                onSignIn = authViewModel::onSignIn,
                onForgotPassword = {},
                onGoogleSignIn = { scope.launch { onGoogleSignIn() } },
                onGitHubSignIn = onGitHubSignIn,
                onSignUp = authViewModel::onSignUp,
                signInLoading = authState.signInLoading,
                signUpLoading = authState.signUpLoading,
                usernameStatus = authState.usernameStatus,
                onUsernameChange = authViewModel::onUsernameChange,
                signUpError = authState.signUpError,
                onClearSignUpError = authViewModel::clearSignUpError,
                signInError = authState.signInError,
                onClearSignInError = authViewModel::clearSignInError,
            )

        } else {
            val pin = addPinAt
            when {
                pin != null -> AddPinScreen(
                    draft = pin,
                    onClose = { closeAddPin() },
                    onSubmit = pinViewModel::create,
                    loading = pinState.saving,
                    errorMessage = pinState.saveError?.message(context),
                )

                tab == TAB_MEMORIES -> MemoryRoute(
                    memoryId = null, // Null opens the latest memory until the memory list exists
                    onBack = { tab = TAB_MAP },
                    onSessionExpired = ::signOut,
                )

                tab == TAB_FRIENDS -> {
                    val username = openFriend
                    if (username == null) {
                        // Keeps the search text when coming back from a profile
                        screens.SaveableStateProvider("friends") {
                            FriendsRoute(onOpenProfile = { openFriend = it }, onSessionExpired = ::signOut)
                        }
                    } else {
                        FriendProfileRoute(username = username, onBack = { openFriend = null }, onSessionExpired = ::signOut)
                    }
                }

                tab == TAB_PROFILE -> ProfileRoute(onSessionExpired = ::signOut)

                else -> {
                    // Reloads the pins every time you come back to the map
                    LaunchedEffect(Unit) { pinViewModel.load() }
                    screens.SaveableStateProvider("map") {
                        MapScreen(pins = pinState.pins, onAddPin = { addPinAt = it }, onNavigate = { tab = it })
                    }
                }
            }
        }
    }
}
