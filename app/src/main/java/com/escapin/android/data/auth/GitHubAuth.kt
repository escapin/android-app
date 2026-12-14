package com.escapin.android.data.auth

import android.content.Context
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import com.escapin.android.BuildConfig
import androidx.core.net.toUri

/** Result type and helpers for GitHub login */

sealed interface GitHubSignInResult {
    data class Code(val code: String) : GitHubSignInResult // One-time code (60 seconds)

    data class Error(val message: String) : GitHubSignInResult
}

/** Flow: Custom Tab to backend, then GitHub, then escapin://auth/github?code=... back to MainActivity */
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
