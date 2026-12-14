package com.escapin.android

import com.escapin.android.ui.screens.pin.message
import com.escapin.android.ui.screens.pin.PinViewModel
import com.escapin.android.ui.screens.pin.PinEvent
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import com.escapin.android.data.pin.PinDraft
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.escapin.android.data.auth.GitHubAuth
import com.escapin.android.data.auth.GitHubSignInResult
import com.escapin.android.data.auth.GoogleSignInResult
import com.escapin.android.data.auth.signInWithGoogle
import com.escapin.android.ui.screens.auth.AuthEvent
import com.escapin.android.ui.screens.auth.AuthScreen
import com.escapin.android.ui.screens.auth.AuthViewModel
import com.escapin.android.ui.screens.amis.AmiProfilRoute
import com.escapin.android.ui.screens.amis.AmisRoute
import com.escapin.android.ui.screens.map.MapScreen
import com.escapin.android.ui.screens.pin.AddPinScreen
import com.escapin.android.ui.screens.profil.ProfilRoute
import com.escapin.android.ui.screens.souvenir.SouvenirRoute
import com.escapin.android.ui.theme.AppTheme
import kotlinx.coroutines.launch

// TEMPORAIRE : true = l'app s'ouvre directement sur la carte, sans connexion (pour tester les écrans).
// Pour tester le Profil, mettre false : sans connexion il n'y a pas de token, et le back refuse GET /users/me.
private const val SKIP_LOGIN_FOR_TESTING = false

// TEMPORAIRE (en attendant la navigation) : true = une fois connecté, l'app ouvre la page Profil
// au lieu de la carte. Remettre false pour retrouver la carte.
private const val SHOW_PROFIL_FOR_TESTING = true

// TEMPORAIRE (en attendant la navigation et la liste des souvenirs) : true = une fois connecté,
// l'app ouvre ton souvenir le plus récent (GET /me/pins). Passe devant SHOW_PROFIL_FOR_TESTING.
// Remettre false pour retrouver le Profil ou la carte.
private const val SHOW_SOUVENIR_FOR_TESTING = true

// TEMPORAIRE (en attendant la navigation) : true = une fois connecté, l'app ouvre la page Amis.
// Un clic sur un ami ouvre son profil, le bouton retour revient à la liste.
// Passe devant SHOW_SOUVENIR_FOR_TESTING et SHOW_PROFIL_FOR_TESTING. Remettre false pour les retrouver.
private const val SHOW_AMIS_FOR_TESTING = true

/** Single activity that shows the auth, map and add-pin screens and handles the GitHub return link. */

class MainActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels { AuthViewModel.Factory }
    private val pinViewModel: PinViewModel by viewModels { PinViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val tokenStore = (application as EscapinApp).tokenStore
        setContent {
            val scope = rememberCoroutineScope()
            val authState by authViewModel.state.collectAsStateWithLifecycle()

            // Une session déjà enregistrée sur le téléphone évite de se reconnecter à chaque lancement.
            var signedIn by rememberSaveable {
                mutableStateOf(SKIP_LOGIN_FOR_TESTING || (application as EscapinApp).tokenStore.hasSession())
            }
            var addPinAt by rememberSaveable { mutableStateOf<PinDraft?>(null) }
            // TEMPORAIRE (page Amis) : pseudo de l'ami dont le profil est ouvert, null = la liste.
            var amiOuvert by rememberSaveable { mutableStateOf<String?>(null) }
            val screens = rememberSaveableStateHolder()

            BackHandler(enabled = amiOuvert != null) { amiOuvert = null }
            val deconnecter = {
                (application as EscapinApp).tokenStore.clear()
                toast(getString(R.string.profil_error_session_expired))
                amiOuvert = null
                signedIn = false
            }

            val pinState by pinViewModel.state.collectAsStateWithLifecycle()

            fun closeAddPin() {
                if (pinState.saving) return
                pinViewModel.clearSaveError()
                addPinAt = null
            }

            BackHandler(enabled = addPinAt != null) { closeAddPin() }

            LaunchedEffect(pinViewModel) {
                pinViewModel.events.collect { event ->
                    when (event) {
                        PinEvent.Created -> addPinAt = null
                        PinEvent.SessionExpired -> {
                            toast(getString(R.string.pin_error_session_expired))
                            pinViewModel.reset()
                            addPinAt = null
                            signedIn = false
                        }
                        is PinEvent.LoadFailed -> toast(event.error.message(this@MainActivity))
                    }
                }
            }

            LaunchedEffect(authViewModel) {
                authViewModel.events.collect { event ->
                    when (event) {
                        is AuthEvent.SignedUp -> {
                            toast(getString(R.string.sign_up_success, event.username))
                            signedIn = true
                        }

                        AuthEvent.SignedIn -> {
                            toast(getString(R.string.sign_in_success))
                            signedIn = true
                        }
                        AuthEvent.GithubFailed -> toast(getString(R.string.auth_github_failed))
                    }
                }
            }

            AppTheme {
                if (!signedIn) {
                    AuthScreen(
                        onSignIn = authViewModel::onSignIn,
                        onForgotPassword = {},
                        onGoogleSignIn = { scope.launch { testGoogleSignIn() } },
                        onGitHubSignIn = { GitHubAuth.startSignIn(this@MainActivity) },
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

                } else if (SHOW_AMIS_FOR_TESTING) {
                    val pseudo = amiOuvert
                    if (pseudo == null) {
                        // Garde le texte de la recherche quand on revient d'un profil.
                        screens.SaveableStateProvider("amis") {
                            AmisRoute(onOuvrirProfil = { amiOuvert = it }, onSessionExpiree = deconnecter)
                        }
                    } else {
                        AmiProfilRoute(pseudo = pseudo, onBack = { amiOuvert = null }, onSessionExpiree = deconnecter)
                    }
                } else if (SHOW_SOUVENIR_FOR_TESTING) {
                    SouvenirRoute(
                        souvenirId = null, // null = le plus récent
                        onBack = { finish() },
                        onSessionExpiree = {
                            (application as EscapinApp).tokenStore.clear()
                            toast(getString(R.string.profil_error_session_expired))
                            signedIn = false
                        },
                    )
                    
                } else if (SHOW_PROFIL_FOR_TESTING) {
                    ProfilRoute(
                        onSessionExpiree = {
                            (application as EscapinApp).tokenStore.clear()
                            toast(getString(R.string.profil_error_session_expired))
                            signedIn = false
                        },
                    )
                    
                } else {
                    val pin = addPinAt
                    if (pin == null) {
                        // Recharges the pins every time you return to the map
                        LaunchedEffect(Unit) { pinViewModel.load() }
                        screens.SaveableStateProvider("map") {
                            MapScreen(pins = pinState.pins, onAddPin = { addPinAt = it })
                        }

                    } else {
                        AddPinScreen(
                            draft = pin,
                            onClose = { closeAddPin() },
                            onSubmit = pinViewModel::create,
                            loading = pinState.saving,
                            errorMessage = pinState.saveError?.message(this@MainActivity),
                        )
                    }
                }
            }
        }
        // Only on a fresh start: a recreated activity must not replay the same link
        if (savedInstanceState == null) handleGitHubRedirect(intent)
    }

    // singleTask: the escapin://auth/github return lands here when the activity already exists
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleGitHubRedirect(intent)
    }

    private fun handleGitHubRedirect(intent: Intent?) {
        val result = GitHubAuth.handleRedirect(intent?.data) ?: return
        intent?.data = null // The code is single use: never replay it (rotation, back, etc)

        when (result) {
            is GitHubSignInResult.Code -> authViewModel.onGithubCode(result.code)
            is GitHubSignInResult.Error -> authViewModel.onGithubFailed()
        }
    }

    // TEMPORARY: shows the result in a Toast until Google is wired to the backend.
    private suspend fun testGoogleSignIn() {
        val message = when (val result = signInWithGoogle(this, getString(R.string.google_web_client_id))) {
            is GoogleSignInResult.Success -> getString(R.string.auth_google_success, result.email)
            is GoogleSignInResult.Error -> getString(R.string.auth_google_error, result.message)
            GoogleSignInResult.Cancelled -> return
        }
        toast(message)
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
