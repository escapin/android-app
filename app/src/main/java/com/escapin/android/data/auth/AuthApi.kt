package com.escapin.android.data.auth

import com.escapin.android.data.network.ApiResult
import com.escapin.android.data.network.apiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody

/** Calls the auth routes of the backend */

class AuthApi(private val client: HttpClient) {
    suspend fun isUsernameAvailable(username: String): ApiResult<UsernameAvailabilityDto> {
        return apiCall {
            client.get("pseudo-availability") {
                parameter("pseudo", username)
            }
        }
    }

    suspend fun register(body: RegisterBody): ApiResult<UserDto> {
        return apiCall {
            client.post("users") {
                setBody(body)
            }
        }
    }

    suspend fun login(body: LoginBody): ApiResult<TokenDto> {
        return apiCall {
            client.post("sessions") {
                setBody(body)
            }
        }
    }

    suspend fun refresh(body: RefreshBody): ApiResult<TokenDto> {
        return apiCall {
            client.post("sessions/refresh") {
                setBody(body)
            }
        }
    }

    suspend fun exchangeGithubCode(body: GithubExchangeBody): ApiResult<TokenDto> {
        return apiCall {
            client.post("auth/github/exchange") {
                setBody(body)
            }
        }
    }

    // The response also has the user, only the tokens are read
    suspend fun signInWithGoogle(body: GoogleAuthBody): ApiResult<TokenDto> {
        return apiCall {
            client.post("auth/google") {
                setBody(body)
            }
        }
    }
}
