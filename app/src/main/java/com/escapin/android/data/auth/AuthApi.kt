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
    suspend fun isPseudoAvailable(pseudo: String): ApiResult<PseudoAvailabilityDto> {
        return apiCall {
            client.get("pseudo-availability") {
                parameter("pseudo", pseudo)
            }
        }
    }

    /** 201 + [UserDto] */
    suspend fun register(body: RegisterBody): ApiResult<UserDto> {
        return apiCall {
            client.post("users") {
                setBody(body)
            }
        }
    }

    /** 201 + [TokenDto] */
    suspend fun login(body: LoginBody): ApiResult<TokenDto> {
        return apiCall {
            client.post("sessions") {
                setBody(body)
            }
        }
    }

    /** 200 + [TokenDto] */
    suspend fun refresh(body: RefreshBody): ApiResult<TokenDto> {
        return apiCall {
            client.post("sessions/refresh") {
                setBody(body)
            }
        }
    }

    /** 200 + [TokenDto] */
    suspend fun exchangeGithubCode(body: GithubExchangeBody): ApiResult<TokenDto> {
        return apiCall {
            client.post("auth/github/exchange") {
                setBody(body)
            }
        }
    }
}
