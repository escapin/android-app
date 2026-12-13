package com.escapin.android.data.auth

import com.escapin.android.data.network.ApiClient
import com.escapin.android.data.network.ApiError
import com.escapin.android.data.network.ApiResult
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** [SessionManager.authorized], utilisé par PinRepository qui passe le token lui-même. */
class SessionManagerTest {

    private class Tokens(var access: String? = "access-1", var refresh: String? = "refresh-1") : StockageTokens {
        override fun accessToken() = access
        override fun refreshToken() = refresh
        override fun isAccessTokenExpired() = false
        override fun save(tokens: TokenDto) {
            access = tokens.accessToken
            refresh = tokens.refreshToken
        }
        override fun clear() {
            access = null
            refresh = null
        }
    }

    private fun session(tokens: Tokens, refreshOk: Boolean): SessionManager {
        val engine = MockEngine {
            if (refreshOk) {
                respond(
                    """{"accessToken":"access-2","refreshToken":"refresh-2","expiresIn":900}""",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
            } else {
                respond("""{"status":401}""", HttpStatusCode.Unauthorized)
            }
        }
        lateinit var client: HttpClient
        val session = SessionManager(tokens) { client }
        client = ApiClient.create(engine, "https://api.test/api/v1/", session)
        return session
    }

    @Test
    fun rejectedToken_isRefreshedAndCallRetriedOnce() = runBlocking {
        val tokensVus = mutableListOf<String>()
        val resultat = session(Tokens(), refreshOk = true).authorized { token ->
            tokensVus += token
            if (token == "access-1") ApiResult.Failure(ApiError.Http(401, null)) else ApiResult.Success("ok")
        }
        assertEquals(ApiResult.Success("ok"), resultat)
        assertEquals(listOf("access-1", "access-2"), tokensVus)
    }

    @Test
    fun refreshRefused_isSessionExpired() = runBlocking {
        val tokens = Tokens()
        val resultat = session(tokens, refreshOk = false).authorized<String> { ApiResult.Failure(ApiError.Http(401, null)) }
        assertEquals(ApiResult.Failure(ApiError.Http(status = 401, code = "session_expired")), resultat)
        assertEquals(null, tokens.refresh)
    }

    @Test
    fun noSession_isSessionExpired() = runBlocking {
        val resultat = session(Tokens(access = null, refresh = null), refreshOk = true).authorized { ApiResult.Success(1) }
        assertEquals(ApiResult.Failure(ApiError.Http(status = 401, code = "session_expired")), resultat)
    }
}
