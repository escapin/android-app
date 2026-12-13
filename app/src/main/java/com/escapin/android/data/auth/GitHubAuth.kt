package com.escapin.android.data.auth

import android.content.Context
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import com.escapin.android.BuildConfig
import androidx.core.net.toUri

sealed interface GitHubSignInResult {
    data class Code(val code: String) : GitHubSignInResult // One-time code (60 seconds)

    data class Error(val message: String) : GitHubSignInResult
}

/**
 * GitHub login
 *
 * 1. The app opens `GET {API}/auth/github` in a Custom Tab: the backend redirects to GitHub
 * 2. The user grants authorization on GitHub, which then returns to the backend (`/auth/github/callback`)
 * 3. The backend creates or retrieves the account, then redirects to `escapin://auth/github?code=...`
 * 4. The app captures this link (via MainActivity’s intent filter) and exchanges the code for the tokens
 */
object GitHubAuth {
    private const val SCHEME = "escapin"
    private const val HOST = "auth"

    fun startSignIn(context: Context) {
        val uri = (BuildConfig.API_BASE_URL + "auth/github").toUri()
        CustomTabsIntent.Builder().build().launchUrl(context, uri)
    }

    fun handleRedirect(uri: Uri?): GitHubSignInResult? {
        if (uri == null || uri.scheme != SCHEME || uri.host != HOST) return null

        uri.getQueryParameter("error")?.let { return GitHubSignInResult.Error(it) }
        val code = uri.getQueryParameter("code") ?: return GitHubSignInResult.Error("missing_code")
        return GitHubSignInResult.Code(code)
    }
}
