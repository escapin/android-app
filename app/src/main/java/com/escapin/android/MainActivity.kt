package com.escapin.android

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.escapin.android.data.auth.GitHubAuth
import com.escapin.android.data.auth.GitHubSignInResult
import com.escapin.android.data.auth.GoogleSignInResult
import com.escapin.android.data.auth.signInWithGoogle
import com.escapin.android.ui.screens.auth.AuthEvent
import com.escapin.android.ui.screens.auth.AuthScreen
import com.escapin.android.ui.screens.auth.AuthViewModel
import com.escapin.android.ui.theme.AppTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels { AuthViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val scope = rememberCoroutineScope()
            val authState by authViewModel.state.collectAsStateWithLifecycle()

            LaunchedEffect(authViewModel) {
                authViewModel.events.collect { event ->
                    when (event) {
                        // TODO : naviguer vers l'écran d'accueil (la carte) quand la navigation existera.
                        is AuthEvent.SignedUp -> toast(getString(R.string.sign_up_success, event.username))
                        AuthEvent.SignedIn -> toast(getString(R.string.sign_in_success))
                        AuthEvent.GithubFailed -> toast(getString(R.string.auth_github_failed))
                    }
                }
            }

            AppTheme {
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
            }
        }
        // Pas au premier lancement : seulement si Android a recréé l'activité depuis le lien de retour.
        if (savedInstanceState == null) handleGitHubRedirect(intent)
    }

    // singleTask : le retour escapin://auth/github arrive ici quand l'activité existe déjà.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleGitHubRedirect(intent)
    }

    private fun handleGitHubRedirect(intent: Intent?) {
        val result = GitHubAuth.handleRedirect(intent?.data) ?: return
        intent?.data = null // le code est à usage unique : ne jamais le rejouer (rotation, retour…)

        when (result) {
            is GitHubSignInResult.Code -> authViewModel.onGithubCode(result.code)
            is GitHubSignInResult.Error -> authViewModel.onGithubFailed()
        }
    }

    // TEMPORAIRE : affiche le résultat en Toast tant que Google n'est pas branché au backend.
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
