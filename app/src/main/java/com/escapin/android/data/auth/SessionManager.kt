package com.escapin.android.data.auth

import com.escapin.android.data.network.ApiError
import com.escapin.android.data.network.ApiResult
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Runs the requests that need an access token, and refreshes it when it has expired
 */
class SessionManager(
    private val api: AuthApi,
    private val tokenStore: TokenStore,
) {
    // The backend replaces the refresh token on each use: only one refresh at a time
    private val mutex = Mutex()

    suspend fun <T> authorized(call: suspend (accessToken: String) -> ApiResult<T>): ApiResult<T> {
        val token = when (val access = accessToken()) {
            is ApiResult.Failure -> return access
            is ApiResult.Success -> access.value
        }
        val result = call(token)
        if (!result.isUnauthorized()) return result

        // Refused by the server: refresh once, then try again
        return when (val renewed = accessToken(rejected = token)) {
            is ApiResult.Failure -> renewed
            is ApiResult.Success -> call(renewed.value)
        }
    }

    private suspend fun accessToken(rejected: String? = null): ApiResult<String> = mutex.withLock {
        val current = tokenStore.accessToken()
        if (current != null && current != rejected && !tokenStore.isAccessTokenExpired()) {
            return@withLock ApiResult.Success(current)
        }

        val refreshToken = tokenStore.refreshToken()
            ?: return@withLock ApiResult.Failure(ApiError.Http(status = 401, code = "session_expired"))

        // Not cancellable: losing the new refresh token would disconnect the user
        withContext(NonCancellable) {
            when (val result = api.refresh(RefreshBody(refreshToken))) {
                is ApiResult.Failure -> {
                    if (result.isUnauthorized()) tokenStore.clear()
                    result
                }

                is ApiResult.Success -> try {
                    tokenStore.save(result.value)
                    ApiResult.Success(result.value.accessToken)
                } catch (_: Exception) {
                    ApiResult.Failure(ApiError.Unknown)
                }
            }
        }
    }

    private fun ApiResult<*>.isUnauthorized(): Boolean {
        return this is ApiResult.Failure && (error as? ApiError.Http)?.status == 401
    }
}
