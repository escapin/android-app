package com.escapin.android.data.auth

import kotlinx.serialization.Serializable

/** Request and response bodies of the auth routes */

/** POST /users */
@Serializable
data class RegisterBody(
    val pseudo: String,
    val email: String,
    val password: String,
    val name: String? = null,
    val surname: String? = null,
    val cguAccepted: Boolean,
)

/** Response POST /users */
@Serializable
data class UserDto(
    val id: Long,
    val pseudo: String,
    val name: String? = null,
    val surname: String? = null,
)

/** POST /sessions */
@Serializable
data class LoginBody(
    val email: String,
    val password: String,
    val deviceName: String? = null,
)

/** Response POST /sessions */
@Serializable
data class TokenDto(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long,
)

/** POST /sessions/refresh */
@Serializable
data class RefreshBody(
    val refreshToken: String,
)

/** Response GET /pseudo-availability */
@Serializable
data class PseudoAvailabilityDto(
    val pseudo: String,
    val available: Boolean,
)

/** POST /auth/github/exchange */
@Serializable
data class GithubExchangeBody(
    val code: String,
    val deviceName: String? = null,
)
