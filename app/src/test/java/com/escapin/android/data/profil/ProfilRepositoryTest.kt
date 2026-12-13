package com.escapin.android.data.profil

import com.escapin.android.data.auth.LoginBody
import com.escapin.android.data.auth.SessionManager
import com.escapin.android.data.auth.StockageTokens
import com.escapin.android.data.auth.TokenDto
import com.escapin.android.data.model.Profil
import com.escapin.android.data.network.ApiClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Teste la liaison Profil ↔ back sans téléphone ni serveur : un faux serveur ([MockEngine])
 * répond comme le back et enregistre les requêtes reçues.
 */
class ProfilRepositoryTest {

    // ─── Faux stockage de tokens et faux serveur ───

    private class TokensEnMemoire(
        var access: String? = "access-1",
        var refresh: String? = "refresh-1",
        var expire: Boolean = false,
    ) : StockageTokens {
        override fun accessToken() = access
        override fun refreshToken() = refresh
        override fun isAccessTokenExpired() = expire
        override fun save(tokens: TokenDto) {
            access = tokens.accessToken
            refresh = tokens.refreshToken
            expire = false
        }
        override fun clear() {
            access = null
            refresh = null
        }
    }

    private class FauxServeur(
        val tokens: TokensEnMemoire = TokensEnMemoire(),
        val image: ImageAEnvoyer? = ImageAEnvoyer(byteArrayOf(1, 2, 3), "image/jpeg", "photo.jpg"),
        val repondre: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ) {
        val requetes = mutableListOf<HttpRequestData>()
        val corps = mutableListOf<String>()

        private val engine = MockEngine { requete ->
            requetes += requete
            corps += (requete.body as? OutgoingContent.ByteArrayContent)?.bytes()?.decodeToString().orEmpty()
            repondre(requete)
        }
        // Comme dans EscapinApp : la session a besoin du client, et le client de la session.
        val client: HttpClient = run {
            lateinit var c: HttpClient
            c = ApiClient.create(engine, "https://api.test/api/v1/", SessionManager(tokens) { c })
            c
        }

        val repository = ProfilRepository(ProfilApi(client)) { image }

        fun chemins() = requetes.map { "${it.method.value} ${it.url.encodedPath}" }
    }

    private fun MockRequestHandleScope.json(texte: String, statut: HttpStatusCode = HttpStatusCode.OK) =
        respond(texte, statut, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))

    private val profilJson = """
        {"id":42,"email":"tamara@escapin.be","name":"Tamara","pseudo":"tamara.andorine","surname":"Andorine",
         "homeCity":"Bruxelles","avatarMediaId":"https://s3.test/avatar.jpg","bannerMediaId":null}
    """.trimIndent()

    private val profilAffiche = Profil(
        id = "42", pseudo = "tamara.andorine", prenom = "Tamara", nom = "Andorine",
        email = "tamara@escapin.be", ville = "Bruxelles", avatar = "https://s3.test/avatar.jpg", nbAmis = 2,
    )

    // ─── Chargement ───

    @Test
    fun charger_mapsBackFieldsAndCountsFriends() = runBlocking {
        val serveur = FauxServeur { requete ->
            when (requete.url.encodedPath) {
                "/api/v1/users/me" -> json(profilJson)
                "/api/v1/me/friends" -> json("""[{"id":1,"pseudo":"a","name":null},{"id":2,"pseudo":"b"}]""")
                else -> error("inattendu : ${requete.url}")
            }
        }

        val resultat = serveur.repository.charger() as ProfilResultat.Succes

        assertEquals(profilAffiche, resultat.profil)
        assertEquals("Bearer access-1", serveur.requetes.first().headers[HttpHeaders.Authorization])
    }

    @Test
    fun charger_mediaIdInsteadOfUrl_asksForTheUrl() = runBlocking {
        val serveur = FauxServeur { requete ->
            when (requete.url.encodedPath) {
                "/api/v1/users/me" -> json("""{"id":42,"pseudo":"t","bannerMediaId":"0d9c1b6e-0000-4000-8000-000000000000"}""")
                "/api/v1/media/0d9c1b6e-0000-4000-8000-000000000000" ->
                    json("""{"id":"0d9c1b6e-0000-4000-8000-000000000000","kind":"banner","url":"https://s3.test/b.jpg"}""")
                else -> json("[]")
            }
        }

        val profil = (serveur.repository.charger() as ProfilResultat.Succes).profil

        assertEquals("https://s3.test/b.jpg", profil.banniere)
        assertNull(profil.avatar)
    }

    @Test
    fun charger_friendsFailing_stillShowsProfile() = runBlocking {
        val serveur = FauxServeur { requete ->
            if (requete.url.encodedPath == "/api/v1/users/me") json(profilJson)
            else json("{}", HttpStatusCode.InternalServerError)
        }

        val profil = (serveur.repository.charger() as ProfilResultat.Succes).profil

        assertEquals(0, profil.nbAmis)
    }

    @Test
    fun charger_serverError() = runBlocking {
        val serveur = FauxServeur { json("""{"status":500,"title":"x"}""", HttpStatusCode.InternalServerError) }
        assertEquals(ProfilResultat.Echec(ProfilErreur.Serveur), serveur.repository.charger())
    }

    // ─── Token ───

    @Test
    fun expiredToken_isRefreshedBeforeTheCall() = runBlocking {
        val tokens = TokensEnMemoire(expire = true)
        val serveur = FauxServeur(tokens) { requete ->
            when (requete.url.encodedPath) {
                "/api/v1/sessions/refresh" -> json("""{"accessToken":"access-2","refreshToken":"refresh-2","expiresIn":900}""")
                "/api/v1/users/me" -> json(profilJson)
                else -> json("[]")
            }
        }

        serveur.repository.charger()

        assertEquals("POST /api/v1/sessions/refresh", serveur.chemins().first())
        assertNull(serveur.requetes.first().headers[HttpHeaders.Authorization])
        assertTrue(serveur.corps.first().contains("\"refreshToken\":\"refresh-1\""))
        assertEquals("Bearer access-2", serveur.requetes[1].headers[HttpHeaders.Authorization])
        assertEquals("refresh-2", tokens.refresh)
    }

    @Test
    fun rejectedToken_isRefreshedAndRequestRetriedOnce() = runBlocking {
        val serveur = FauxServeur { requete ->
            val token = requete.headers[HttpHeaders.Authorization]
            when {
                requete.url.encodedPath == "/api/v1/sessions/refresh" ->
                    json("""{"accessToken":"access-2","refreshToken":"refresh-2","expiresIn":900}""")
                token == "Bearer access-1" -> json("""{"status":401,"code":"invalid_access_token"}""", HttpStatusCode.Unauthorized)
                requete.url.encodedPath == "/api/v1/users/me" -> json(profilJson)
                else -> json("[]")
            }
        }

        val resultat = serveur.repository.charger()

        assertTrue(resultat is ProfilResultat.Succes)
        assertEquals(
            listOf("GET /api/v1/users/me", "POST /api/v1/sessions/refresh", "GET /api/v1/users/me", "GET /api/v1/me/friends"),
            serveur.chemins(),
        )
    }

    @Test
    fun refreshRefused_sessionExpiredAndTokensCleared() = runBlocking {
        val tokens = TokensEnMemoire(expire = true)
        val serveur = FauxServeur(tokens) {
            json("""{"status":401,"code":"INVALID_REFRESH_TOKEN"}""", HttpStatusCode.Unauthorized)
        }

        assertEquals(ProfilResultat.Echec(ProfilErreur.SessionExpiree), serveur.repository.charger())
        assertNull(tokens.refresh)
    }

    @Test
    fun wrongPassword401_onLogin_noRefreshNoRetry() = runBlocking {
        val serveur = FauxServeur { json("""{"status":401,"code":"invalid_credentials"}""", HttpStatusCode.Unauthorized) }

        val reponse = serveur.client.post("sessions") { setBody(LoginBody("a@b.be", "mauvais")) }

        assertEquals(HttpStatusCode.Unauthorized, reponse.status)
        assertEquals(listOf("POST /api/v1/sessions"), serveur.chemins())
        assertNull(serveur.requetes.single().headers[HttpHeaders.Authorization])
    }

    // ─── Enregistrement ───

    @Test
    fun enregistrer_nothingChanged_noCall() = runBlocking {
        val serveur = FauxServeur { error("aucun appel attendu") }

        val resultat = serveur.repository.enregistrer(profilAffiche, profilAffiche.copy(ville = " Bruxelles "))

        assertEquals(ProfilResultat.Succes(profilAffiche), resultat)
        assertTrue(serveur.requetes.isEmpty())
    }

    @Test
    fun enregistrer_sendsOnlyChangedFields_keepsFriendsCount() = runBlocking {
        val serveur = FauxServeur { requete ->
            assertEquals(HttpMethod.Patch, requete.method)
            json(profilJson.replace("Bruxelles", "Liège"))
        }

        val resultat = serveur.repository.enregistrer(profilAffiche, profilAffiche.copy(ville = "Liège"))

        assertEquals(listOf("PATCH /api/v1/users/me/change-data"), serveur.chemins())
        assertEquals("""{"homeCity":"Liège"}""", serveur.corps.single())
        val profil = (resultat as ProfilResultat.Succes).profil
        assertEquals("Liège", profil.ville)
        assertEquals(2, profil.nbAmis)
    }

    @Test
    fun enregistrer_newPseudo_checksAvailabilityFirst() = runBlocking {
        val serveur = FauxServeur { requete ->
            when (requete.url.encodedPath) {
                "/api/v1/pseudo-availability" -> json("""{"pseudo":"tam","available":false}""")
                else -> error("ne doit pas enregistrer un pseudo pris")
            }
        }

        val resultat = serveur.repository.enregistrer(profilAffiche, profilAffiche.copy(pseudo = "tam"))

        assertEquals(ProfilResultat.Echec(ProfilErreur.PseudoPris), resultat)
        assertEquals("tam", serveur.requetes.single().url.parameters["pseudo"])
    }

    @Test
    fun enregistrer_invalidPseudo_noCall() = runBlocking {
        val serveur = FauxServeur { error("aucun appel attendu") }
        val resultat = serveur.repository.enregistrer(profilAffiche, profilAffiche.copy(pseudo = "Tamara-A"))
        assertEquals(ProfilResultat.Echec(ProfilErreur.PseudoInvalide), resultat)
    }

    @Test
    fun enregistrer_newAvatar_uploadsThenPatchesWithMediaId() = runBlocking {
        val serveur = FauxServeur { requete ->
            when (requete.url.encodedPath) {
                "/api/v1/media" -> json(
                    """{"id":"11111111-2222-4333-8444-555555555555","kind":"avatar","url":"https://s3.test/new.jpg"}""",
                    HttpStatusCode.Created,
                )
                else -> json(profilJson.replace("https://s3.test/avatar.jpg", "https://s3.test/new.jpg"))
            }
        }

        val resultat = serveur.repository.enregistrer(profilAffiche, profilAffiche.copy(avatar = "content://media/picker/1"))

        assertEquals(listOf("POST /api/v1/media", "PATCH /api/v1/users/me/change-data"), serveur.chemins())
        val envoi = serveur.requetes.first().body
        assertTrue(envoi.contentType.toString().startsWith("multipart/form-data"))
        assertEquals("""{"avatarMediaId":"11111111-2222-4333-8444-555555555555"}""", serveur.corps[1])
        assertEquals("https://s3.test/new.jpg", (resultat as ProfilResultat.Succes).profil.avatar)
    }

    @Test
    fun enregistrer_unreadableImage() = runBlocking {
        val serveur = FauxServeur(image = null) { error("aucun appel attendu") }
        val resultat = serveur.repository.enregistrer(profilAffiche, profilAffiche.copy(banniere = "content://x"))
        assertEquals(ProfilResultat.Echec(ProfilErreur.ImageIllisible), resultat)
    }

    @Test
    fun enregistrer_emailTaken_backAnswers500() = runBlocking {
        val serveur = FauxServeur { json("""{"status":500}""", HttpStatusCode.InternalServerError) }
        val resultat = serveur.repository.enregistrer(profilAffiche, profilAffiche.copy(email = "Autre@Escapin.be "))
        assertEquals(ProfilResultat.Echec(ProfilErreur.EmailPeutEtrePris), resultat)
        assertEquals("""{"email":"autre@escapin.be"}""", serveur.corps.single())
    }

    @Test
    fun enregistrer_rateLimited() = runBlocking {
        val serveur = FauxServeur { json("""{"status":429,"code":"rate_limited"}""", HttpStatusCode.TooManyRequests) }
        val resultat = serveur.repository.enregistrer(profilAffiche, profilAffiche.copy(prenom = "Tam"))
        assertEquals(ProfilResultat.Echec(ProfilErreur.TropDeRequetes), resultat)
    }

    // ─── Fonctions pures ───

    @Test
    fun changementsTexte_onlyDifferences() {
        val body = changementsTexte(profilAffiche, profilAffiche.copy(prenom = " Tam ", nom = "Andorine", ville = ""))
        assertEquals(ModificationProfilBody(name = "Tam", homeCity = ""), body)
        assertFalse(body.estVide)
        assertTrue(changementsTexte(profilAffiche, profilAffiche).estVide)
    }

    @Test
    fun estNouvelleImage_onlyPhoneImages() {
        assertTrue(estNouvelleImage("content://media/picker/1"))
        assertFalse(estNouvelleImage("https://s3.test/avatar.jpg"))
        assertFalse(estNouvelleImage(null))
    }
}
