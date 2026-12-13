package com.escapin.android.data.auth

/** Sign-up errors that the UI can display */
enum class SignUpError {
    EmailTaken,
    InvalidEmail,
    InvalidPassword,
    CompromisedPassword,
    UsernameTaken,
    RateLimited,
    Network,
    Server,

    /** Account created but login failed */
    AccountCreatedLoginFailed,
    Unknown,
}

/** Error in step 1 */
fun SignUpError.concernsFirstStep(): Boolean {
    return when (this) {
        SignUpError.EmailTaken,
        SignUpError.InvalidEmail,
        SignUpError.InvalidPassword,
        SignUpError.CompromisedPassword,
            -> true
        else -> false
    }
}