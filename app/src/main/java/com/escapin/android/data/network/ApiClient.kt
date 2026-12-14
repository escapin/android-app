package com.escapin.android.data.network

import com.escapin.android.data.auth.SessionManager
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.plugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.util.AttributeKey
import kotlinx.serialization.json.Json

/** Builds the Ktor client with JSON, timeouts and the base URL */

object ApiClient {
    fun create(baseUrl: String, session: SessionManager? = null): HttpClient =
        create(OkHttp.create(), baseUrl, session)

    /** Same client with any engine, a fake server in tests */
    internal fun create(engine: HttpClientEngine, baseUrl: String, session: SessionManager?): HttpClient {
        val client = HttpClient(engine) {
            expectSuccess = false

            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        explicitNulls = false
                    },
                )
            }
            install(HttpTimeout) {
                connectTimeoutMillis = 10_000
                socketTimeoutMillis = 20_000
                requestTimeoutMillis = 25_000
            }
            defaultRequest {
                url(baseUrl)
                contentType(ContentType.Application.Json)
            }
        }
        if (session != null) client.addToken(session)
        return client
    }

    private fun HttpClient.addToken(session: SessionManager) {
        plugin(HttpSend).intercept { request ->
            // No token on refresh or sign-in: a 401 there means a wrong password, not an expired token
            if (request.attributes.contains(NoToken) || request.isSignInMode()) return@intercept execute(request)

            // Signed out: the request goes without a token
            val token = session.hasValidAccessToken() ?: return@intercept execute(request)
            request.headers[HttpHeaders.Authorization] = "Bearer $token"

            val call = execute(request)
            if (call.response.status != HttpStatusCode.Unauthorized) return@intercept call

            // Token refused: one retry with a fresh token, a failed refresh gives back the 401
            val newValue = session.renew(tokenRejected = token) ?: return@intercept call
            request.headers[HttpHeaders.Authorization] = "Bearer $newValue"
            execute(request)
        }
    }
}

/** Sign-in routes: /sessions except /sessions/current, and /auth */
private fun HttpRequestBuilder.isSignInMode(): Boolean {
    val segments = url.encodedPathSegments
    return "auth" in segments || ("sessions" in segments && "current" !in segments)
}

/** Marks a request that must not get the token */
internal val NoToken = AttributeKey<Unit>("SansToken")
