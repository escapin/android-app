package com.escapin.android.data.auth

import com.escapin.android.data.network.ApiError
import com.escapin.android.data.network.ApiResult
import com.escapin.android.data.network.SansToken
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import java.io.IOException

/**
 * Ce dont la session a besoin pour lire et ranger les tokens. [TokenStore] le fait sur le
 * téléphone (chiffré) ; les tests utilisent un simple stockage en mémoire.
 */
interface StockageTokens {
    fun accessToken(): String?
    fun refreshToken(): String?
    fun isAccessTokenExpired(): Boolean
    fun save(tokens: TokenDto)
    fun clear()
}

/**
 * Donne un access token valide à [com.escapin.android.data.network.ApiClient], et le renouvelle
 * avec `POST /sessions/refresh` quand il expire.
 *
 * Le back renvoie un nouveau refresh token à chaque refresh et invalide l'ancien : deux refresh en
 * même temps feraient échouer le second. Le [Mutex] garantit qu'un seul refresh part à la fois ;
 * les autres requêtes attendent et réutilisent le token obtenu.
 *
 * @param client fourni plus tard (lambda) car le client HTTP a lui-même besoin de cette classe.
 */
class SessionManager(
    private val stockage: StockageTokens,
    private val client: () -> HttpClient,
) {
    private val verrou = Mutex()

    /** Token à mettre dans l'en-tête, renouvelé d'abord s'il a expiré. `null` = pas connecté. */
    suspend fun accessTokenValide(): String? {
        val token = stockage.accessToken() ?: return null
        if (!stockage.isAccessTokenExpired()) return token
        return renouveler(tokenRefuse = token)
    }

    /**
     * Pour le code qui passe le token lui-même (PinRepository, `bearerAuth(token)`) : appelle [call]
     * avec un token valide et, si le back répond 401, renouvelle la session et réessaie une fois.
     * Sans session (ou refresh refusé) : échec 401 `session_expired`. Refresh impossible pour une
     * autre raison (réseau, 500…) : échec [ApiError.Network], les tokens sont gardés.
     */
    suspend fun <T> authorized(call: suspend (accessToken: String) -> ApiResult<T>): ApiResult<T> {
        val token = accessTokenValide() ?: return ApiResult.Failure(sansToken())
        val result = call(token)
        if (!result.isUnauthorized()) return result

        val nouveau = renouveler(tokenRefuse = token) ?: return ApiResult.Failure(sansToken())
        return call(nouveau)
    }

    private fun sansToken(): ApiError =
        if (stockage.refreshToken() == null) ApiError.Http(status = 401, code = "session_expired") else ApiError.Network

    private fun ApiResult<*>.isUnauthorized(): Boolean =
        this is ApiResult.Failure && (error as? ApiError.Http)?.status == 401

    /**
     * Renouvelle la session et rend le nouvel access token, ou `null` si c'est impossible.
     *
     * @param tokenRefuse le token qui vient d'échouer. Si une autre requête a déjà renouvelé la
     *   session pendant qu'on attendait le verrou, on reprend directement son token.
     */
    suspend fun renouveler(tokenRefuse: String?): String? = verrou.withLock {
        val actuel = stockage.accessToken()
        if (actuel != null && actuel != tokenRefuse && !stockage.isAccessTokenExpired()) return@withLock actuel

        val refreshToken = stockage.refreshToken() ?: return@withLock null
        try {
            val reponse = client().post("sessions/refresh") {
                attributes.put(SansToken, Unit)
                setBody(RefreshBody(refreshToken))
            }
            when {
                reponse.status.isSuccess() -> {
                    val tokens = reponse.body<TokenDto>()
                    stockage.save(tokens)
                    tokens.accessToken
                }
                // Refresh token expiré (15 jours) ou session révoquée : il faut se reconnecter.
                reponse.status == HttpStatusCode.Unauthorized -> {
                    stockage.clear()
                    null
                }
                // 429, 500… : on garde les tokens, un prochain essai pourra réussir.
                else -> null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            null // pas de réseau : on garde les tokens
        } catch (_: SerializationException) {
            null
        }
    }
}
