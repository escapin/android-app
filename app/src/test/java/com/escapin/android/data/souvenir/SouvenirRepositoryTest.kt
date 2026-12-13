package com.escapin.android.data.souvenir

import com.escapin.android.data.auth.SessionManager
import com.escapin.android.data.auth.StockageTokens
import com.escapin.android.data.auth.TokenDto
import com.escapin.android.data.model.Souvenir
import com.escapin.android.data.network.ApiClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Teste la liaison Souvenirs ↔ back sans téléphone ni serveur : un faux serveur ([MockEngine])
 * répond comme le back (JSON copié de `features/pins/PinDto.kt`).
 */
class SouvenirRepositoryTest {

    private class TokensEnMemoire(var access: String? = "access-1", var refresh: String? = "refresh-1") : StockageTokens {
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

    private class FauxServeur(val repondre: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) {
        val requetes = mutableListOf<HttpRequestData>()
        private val engine = MockEngine { requete ->
            requetes += requete
            repondre(requete)
        }
        val client: HttpClient = run {
            lateinit var c: HttpClient
            c = ApiClient.create(engine, "https://api.test/api/v1/", SessionManager(TokensEnMemoire()) { c })
            c
        }
        val repository = SouvenirRepository(SouvenirApi(client))
        fun chemins() = requetes.map { "${it.method.value} ${it.url.encodedPath}" }
    }

    private fun MockRequestHandleScope.json(texte: String, statut: HttpStatusCode = HttpStatusCode.OK) =
        respond(texte, statut, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))

    private val santorin = """
        {"id":7,"owner":{"id":42,"pseudo":"tamara","name":"Tamara","avatarMediaId":null},
         "title":"Mer remplie d'eau","description":"Une mer chaude.","place":"Santorin, Grèce","countryCode":"gr",
         "latitude":36.39,"longitude":25.46,"pinDate":"2026-08-12","visibility":"friends","favorite":true,
         "createdAt":"2026-08-12T18:00:00Z",
         "participants":[{"id":3,"pseudo":"carine.l","name":"Carine","avatarMediaId":null},
                         {"id":4,"pseudo":"jules","name":null,"avatarMediaId":null}],
         "photos":[{"id":"a","kind":"pin_photo","url":"https://s3.test/1.jpg","thumbnailUrl":"https://s3.test/1-t.jpg","width":800,"height":600,"expiresAt":"2026-12-13T17:00:00Z"},
                   {"id":"b","kind":"pin_photo","url":"https://s3.test/2.jpg","thumbnailUrl":null,"width":800,"height":600,"expiresAt":"2026-12-13T17:00:00Z"}]}
    """.trimIndent()

    private val sansRien = """
        {"id":8,"owner":{"id":42,"pseudo":"tamara","name":"Tamara","avatarMediaId":null},
         "title":"Pause","description":null,"place":null,"countryCode":null,"latitude":50.4,"longitude":4.4,
         "pinDate":"2026-07-01","visibility":"private","favorite":false,"createdAt":"2026-07-01T10:00:00Z",
         "participants":[],"photos":[]}
    """.trimIndent()

    @Test
    fun charger_mapsPinToSouvenir() = runBlocking {
        val serveur = FauxServeur { json("[$santorin,$sansRien]") }

        val resultat = serveur.repository.charger("7") as SouvenirResultat.Succes

        assertEquals(
            Souvenir(
                id = "7",
                titre = "Mer remplie d'eau",
                lieu = "Santorin, Grèce",
                date = "2026-08-12",
                avecQui = listOf("Carine", "jules"),
                description = "Une mer chaude.",
                couverture = "https://s3.test/1.jpg",
                photos = listOf("https://s3.test/2.jpg"),
                favori = true,
            ),
            resultat.souvenir,
        )
        assertEquals(listOf("GET /api/v1/me/pins"), serveur.chemins())
        assertEquals("Bearer access-1", serveur.requetes.first().headers[HttpHeaders.Authorization])
    }

    @Test
    fun charger_pinWithoutOptionalFields_givesEmptyTexts() = runBlocking {
        val serveur = FauxServeur { json("[$sansRien]") }

        val souvenir = (serveur.repository.charger("8") as SouvenirResultat.Succes).souvenir

        assertEquals("", souvenir.lieu)
        assertEquals("", souvenir.description)
        assertEquals("", souvenir.couverture)
        assertEquals(emptyList<String>(), souvenir.photos)
        assertEquals(emptyList<String>(), souvenir.avecQui)
    }

    @Test
    fun charger_withoutId_takesMostRecent() = runBlocking {
        val serveur = FauxServeur { json("[$sansRien,$santorin]") }

        assertEquals("8", (serveur.repository.charger(null) as SouvenirResultat.Succes).souvenir.id)
    }

    @Test
    fun charger_noPinsAtAll_isAucun() = runBlocking {
        val serveur = FauxServeur { json("[]") }

        assertEquals(SouvenirResultat.Aucun, serveur.repository.charger(null))
    }

    @Test
    fun charger_unknownId_isIntrouvable() = runBlocking {
        val serveur = FauxServeur { json("[$santorin]") }

        assertEquals(SouvenirResultat.Echec(SouvenirErreur.Introuvable), serveur.repository.charger("999"))
    }

    @Test
    fun charger_refreshRefused_isSessionExpiree() = runBlocking {
        val serveur = FauxServeur { json("""{"status":401,"code":"unauthorized"}""", HttpStatusCode.Unauthorized) }

        assertEquals(SouvenirResultat.Echec(SouvenirErreur.SessionExpiree), serveur.repository.charger("7"))
    }

    @Test
    fun charger_rateLimited_isTropDeRequetes() = runBlocking {
        val serveur = FauxServeur { json("{}", HttpStatusCode.TooManyRequests) }

        assertEquals(SouvenirResultat.Echec(SouvenirErreur.TropDeRequetes), serveur.repository.charger("7"))
    }
}
