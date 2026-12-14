package com.escapin.android

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.escapin.android.data.auth.GitHubAuth
import com.escapin.android.data.auth.GitHubSignInResult
import com.escapin.android.data.auth.GoogleSignInResult
import com.escapin.android.data.auth.signInWithGoogle
import com.escapin.android.ui.screens.auth.AuthViewModel
import com.escapin.android.ui.screens.pin.PinViewModel
import com.escapin.android.ui.theme.overrideConfiguration
import com.escapin.android.ui.theme.savedThemeMode

/** Single activity that hosts the app and handles the Google and GitHub sign-in returns */

class MainActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels { AuthViewModel.Factory }
    private val pinViewModel: PinViewModel by viewModels { PinViewModel.Factory }

    // Applies the theme chosen in the settings before any resource is loaded
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        newBase.savedThemeMode().overrideConfiguration()?.let(::applyOverrideConfiguration)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            AppRoot(
                app = application as EscapinApp,
                authViewModel = authViewModel,
                pinViewModel = pinViewModel,
                onGoogleSignIn = ::googleSignIn,
                onGitHubSignIn = { GitHubAuth.startSignIn(this@MainActivity) },
            )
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

    private suspend fun googleSignIn() {
        when (val result = signInWithGoogle(this, getString(R.string.google_web_client_id))) {
            is GoogleSignInResult.Success -> authViewModel.onGoogleToken(result.idToken)
            is GoogleSignInResult.Error ->
                Toast.makeText(this, getString(R.string.auth_google_error, result.message), Toast.LENGTH_LONG).show()
            GoogleSignInResult.Cancelled -> Unit
        }
    }
}
