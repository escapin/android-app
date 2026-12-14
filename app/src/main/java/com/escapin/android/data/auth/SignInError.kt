package com.escapin.android.data.auth

/** Sign-in errors that the UI can display */

enum class SignInError {
    InvalidCredentials,
    RateLimited,
    Network,
    Server,

    GithubFailed,
    GoogleFailed,
    GoogleNoAccount,
    GoogleEmailTaken,
    Unknown,
}
