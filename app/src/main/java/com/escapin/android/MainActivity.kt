package com.escapin.android

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.escapin.android.data.auth.GitHubAuth
import com.escapin.android.data.auth.GitHubSignInResult
import com.escapin.android.data.auth.GoogleSignInResult
import com.escapin.android.data.auth.signInWithGoogle
import com.escapin.android.ui.screens.auth.AuthEvent
import com.escapin.android.ui.screens.auth.AuthScreen
import com.escapin.android.ui.screens.auth.AuthViewModel
import com.escapin.android.ui.screens.auth.SignInScreen
import com.escapin.android.ui.screens.map.MapScreen
import com.escapin.android.ui.theme.AppTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val scope = rememberCoroutineScope()
            val authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory)
            val authState by authViewModel.state.collectAsStateWithLifecycle()

            LaunchedEffect(authViewModel) {
                authViewModel.events.collect { event ->
                    when (event) {
                        // TODO : la suite de l'app
                        is AuthEvent.SignedUp -> Toast.makeText(
                            this@MainActivity,
                            getString(R.string.sign_up_success, event.username),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
            }

            AppTheme {
                AuthScreen(
                    onSignIn = { _, _ -> },
                    onForgotPassword = {},
                    onGoogleSignIn = { scope.launch { testGoogleSignIn() } },
                    onGitHubSignIn = { GitHubAuth.startSignIn(this@MainActivity, getString(R.string.github_client_id)) },
                    onSignUp = authViewModel::onSignUp,
                    signUpLoading = authState.signUpLoading,
                    usernameStatus = authState.usernameStatus,
                    onUsernameChange = authViewModel::onUsernameChange,
                    signUpError = authState.signUpError,
                    onClearSignUpError = authViewModel::clearSignUpError,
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

    // TEMPORAIRE : affiche le résultat en Toast tant que le backend n'existe pas.
    private fun handleGitHubRedirect(intent: Intent?) {
        val message = when (val result = GitHubAuth.handleRedirect(intent?.data) ?: return) {
            is GitHubSignInResult.Success -> getString(R.string.auth_github_success)
            is GitHubSignInResult.Error -> getString(R.string.auth_github_error, result.message)
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    // TEMPORAIRE : affiche le résultat en Toast tant que le backend n'existe pas.
    private suspend fun testGoogleSignIn() {
        val message = when (val result = signInWithGoogle(this, getString(R.string.google_web_client_id))) {
            is GoogleSignInResult.Success -> getString(R.string.auth_google_success, result.email)
            is GoogleSignInResult.Error -> getString(R.string.auth_google_error, result.message)
            GoogleSignInResult.Cancelled -> return
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}