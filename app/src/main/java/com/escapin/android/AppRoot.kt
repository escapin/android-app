package com.escapin.android

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.escapin.android.data.map.PinType
import com.escapin.android.data.pin.PinDraft
import com.escapin.android.ui.components.AppNavBar
import com.escapin.android.ui.components.AppNavItem
import com.escapin.android.ui.components.OfflineBanner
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
    val online by app.networkMonitor.isOnline.collectAsStateWithLifecycle(initialValue = true)

    var signedIn by rememberSaveable { mutableStateOf(SKIP_LOGIN_FOR_TESTING || app.tokenStore.hasSession()) }
    var tab by rememberSaveable { mutableIntStateOf(TAB_MAP) }
    var addPinAt by rememberSaveable { mutableStateOf<PinDraft?>(null) }
    var openFriend by rememberSaveable { mutableStateOf<String?>(null) }
    var openMemory by rememberSaveable { mutableStateOf<String?>(null) }
    var memoryFromMap by rememberSaveable { mutableStateOf(false) }
    val screens = rememberSaveableStateHolder()

    fun closeMemory() {
        openMemory = null
        if (memoryFromMap) {
            memoryFromMap = false
            tab = TAB_MAP
        }
    }

    fun signOut() {
        app.tokenStore.clear()
        // The saved data belongs to this account only
        scope.launch { app.database.clear() }
        toast(context.getString(R.string.profile_error_session_expired))
        openFriend = null
        openMemory = null
        memoryFromMap = false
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
    BackHandler(enabled = openMemory != null) { closeMemory() }
    BackHandler(enabled = signedIn && tab != TAB_MAP && openFriend == null && openMemory == null) { tab = TAB_MAP }

    LaunchedEffect(pinViewModel) {
        pinViewModel.events.collect { event ->
            when (event) {
                PinEvent.Created -> addPinAt = null
                PinEvent.SessionExpired -> {
                    toast(context.getString(R.string.pin_error_session_expired))
                    pinViewModel.reset()
                    app.database.clear()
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
                // Cleared before the first load, in case data of another account is still saved
                is AuthEvent.SignedUp -> {
                    toast(context.getString(R.string.sign_up_success, event.username))
                    app.database.clear()
                    signedIn = true
                }
                AuthEvent.SignedIn -> {
                    toast(context.getString(R.string.sign_in_success))
                    app.database.clear()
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
            // Sub pages have their own back button, so the nav bar only shows on the tabs
            val showNavBar = pin == null && openFriend == null && openMemory == null

            Column(modifier = Modifier.fillMaxSize()) {
                OfflineBanner(visible = !online)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        // The offline banner already sits below the status bar
                        .then(if (!online) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier)
                        // The nav bar already sits above the system navigation bar
                        .then(if (showNavBar) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier),
                ) {
                    when {
                        pin != null -> AddPinScreen(
                            draft = pin,
                            onClose = { closeAddPin() },
                            onSubmit = pinViewModel::create,
                            loading = pinState.saving,
                            errorMessage = pinState.saveError?.message(context),
                        )

                        tab == TAB_MEMORIES -> MemoryRoute(
                            openMemoryId = openMemory,
                            onOpen = { openMemory = it },
                            onBack = { closeMemory() },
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
                                MapScreen(
                                    pins = pinState.pins,
                                    onAddPin = { addPinAt = it },
                                    onPinOpen = { mapPin ->
                                        // Memory page reads my pins only, so friends pins have no page yet
                                        if (mapPin.type == PinType.Mine) {
                                            memoryFromMap = true
                                            openMemory = mapPin.id
                                            tab = TAB_MEMORIES
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                if (showNavBar) {
                    AppNavBar(
                        items = listOf(
                            AppNavItem(stringResource(R.string.nav_map), R.drawable.ic_nav_map),
                            AppNavItem(stringResource(R.string.nav_memories), R.drawable.ic_nav_memories),
                            AppNavItem(stringResource(R.string.nav_friends), R.drawable.ic_nav_friends),
                            AppNavItem(stringResource(R.string.nav_profile), R.drawable.ic_nav_profile),
                        ),
                        selectedIndex = tab,
                        onSelect = { tab = it },
                    )
                }
            }
        }
    }
}
