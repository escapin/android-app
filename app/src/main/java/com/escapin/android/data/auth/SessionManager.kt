package com.escapin.android.data.auth

import com.escapin.android.data.network.ApiError
import com.escapin.android.data.network.ApiResult
import com.escapin.android.data.network.NoToken
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException

/** Token storage interface and the session manager that renews tokens */

/** Where the session reads and stores tokens, encrypted on the phone and in memory in tests */
interface TokenStorage {
    fun accessToken(): String?
    fun refreshToken(): String?
    fun isAccessTokenExpired(): Boolean
    fun save(tokens: TokenDto)
    fun clear()
}

/** Gives a valid access token and renews it with one refresh at a time, since each refresh invalidates the old token */
class SessionManager(
    private val storage: TokenStorage,
    private val client: () -> HttpClient,
) {
    private val lock = Mutex()

    /** Access token, renewed first if expired, null when signed out */
    suspend fun hasValidAccessToken(): String? {
        val token = storage.accessToken() ?: return null
        if (!storage.isAccessTokenExpired()) return token
        return renew(tokenRejected = token)
    }

    /** Calls [call] with a valid token and retries once after a 401, network errors keep the tokens */
    suspend fun <T> authorized(call: suspend (accessToken: String) -> ApiResult<T>): ApiResult<T> {
        val token = hasValidAccessToken() ?: return ApiResult.Failure(noToken())
        val result = call(token)
        if (!result.isUnauthorized()) return result

        val newValue = renew(tokenRejected = token) ?: return ApiResult.Failure(noToken())
        return call(newValue)
    }

    private fun noToken(): ApiError =
        if (storage.refreshToken() == null) ApiError.Http(status = 401, code = "session_expired") else ApiError.Network

    private fun ApiResult<*>.isUnauthorized(): Boolean =
        this is ApiResult.Failure && (error as? ApiError.Http)?.status == 401

    /** Returns a new access token or null, reuses the token of a refresh done while waiting for the lock */
    suspend fun renew(tokenRejected: String?): String? = lock.withLock {
        val current = storage.accessToken()
        if (current != null && current != tokenRejected && !storage.isAccessTokenExpired()) return@withLock current

        val refreshToken = storage.refreshToken() ?: return@withLock null
        try {
            val response = client().post("sessions/refresh") {
                attributes.put(NoToken, Unit)
                setBody(RefreshBody(refreshToken))
            }
            when {
                response.status.isSuccess() -> {
                    val tokens = response.body<TokenDto>()
                    storage.save(tokens)
                    tokens.accessToken
                }
                // Refresh token expired or session revoked: the user must sign in again
                response.status == HttpStatusCode.Unauthorized -> {
                    storage.clear()
                    null
                }
                // 429 or 5xx: keep the tokens so a later try can work
                else -> null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            null // No network: keep the tokens
        } catch (_: SerializationException) {
            null
        }
    }
}
