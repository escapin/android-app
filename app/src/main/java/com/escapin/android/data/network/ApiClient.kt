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

/**
 * Ktor client (with JSON, timeouts and base URL)
 *
 * Avec une [SessionManager], chaque requête part avec `Authorization: Bearer <accessToken>` :
 * - si le token est expiré (15 min), il est renouvelé avant d'envoyer la requête ;
 * - si le back répond quand même 401, le token est renouvelé et la requête renvoyée une fois.
 * Les écrans n'ont donc rien à faire pour le token : ils appellent l'API, c'est tout.
 */

object ApiClient {
    fun create(baseUrl: String, session: SessionManager? = null): HttpClient =
        create(OkHttp.create(), baseUrl, session)

    /** Même client, avec un moteur au choix (un faux serveur dans les tests). */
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
        if (session != null) client.ajouterToken(session)
        return client
    }

    private fun HttpClient.ajouterToken(session: SessionManager) {
        plugin(HttpSend).intercept { request ->
            // Pas de token sur le refresh lui-même, ni sur la connexion : un 401 y veut dire
            // « mauvais mot de passe », pas « token expiré ».
            if (request.attributes.contains(SansToken) || request.estConnexion()) return@intercept execute(request)

            // Pas connecté : la requête part sans token (inscription, connexion…).
            val token = session.accessTokenValide() ?: return@intercept execute(request)
            request.headers[HttpHeaders.Authorization] = "Bearer $token"

            val call = execute(request)
            if (call.response.status != HttpStatusCode.Unauthorized) return@intercept call

            // Token refusé (session révoquée côté serveur, horloge du téléphone décalée…) :
            // un seul nouvel essai avec un token neuf. Si le refresh échoue, on rend le 401.
            val nouveau = session.renouveler(tokenRefuse = token) ?: return@intercept call
            request.headers[HttpHeaders.Authorization] = "Bearer $nouveau"
            execute(request)
        }
    }
}

/** `/sessions…` (sauf `/sessions/current`) et `/auth/…` : les routes de connexion. */
private fun HttpRequestBuilder.estConnexion(): Boolean {
    val segments = url.encodedPathSegments
    return "auth" in segments || ("sessions" in segments && "current" !in segments)
}

/** À mettre sur une requête qui ne doit pas recevoir le token (le refresh). */
internal val SansToken = AttributeKey<Unit>("SansToken")
