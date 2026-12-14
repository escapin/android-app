package com.escapin.android.data.auth

/** Sign-up form data and username check status */

data class SignUpRequest(
    val username: String,
    val email: String,
    val password: String,
    val firstName: String?,
    val lastName: String?,
    val newsletter: Boolean,
)

sealed interface UsernameStatus {
    data object Idle : UsernameStatus

    data object Checking : UsernameStatus

    data object Available : UsernameStatus

    data object Taken : UsernameStatus
}
