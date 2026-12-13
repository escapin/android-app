package com.escapin.android.data.amis

import com.escapin.android.data.auth.SessionManager
import com.escapin.android.data.auth.StockageTokens
import com.escapin.android.data.auth.TokenDto
import com.escapin.android.data.model.ActiviteAmi
import com.escapin.android.data.model.Ami
import com.escapin.android.data.model.DemandeAmi
import com.escapin.android.data.model.ProfilPublic
import com.escapin.android.data.model.UtilisateurTrouve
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections

/**
 * Teste la liaison Amis ↔ back sans téléphone ni serveur : un faux serveur ([MockEngine])
 * répond comme le back (routes de `FriendListRoutes` et `GET /users/{pseudo}`).
 */
class AmisRepositoryTest {

    // ─── Faux stockage de tokens et faux serveur ───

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

    private class FauxServeur(
        var maintenant: Long = 1_000_000L,
        val repondre: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ) {
        // Les appels de charger() partent en parallèle : liste protégée.
        val requetes: MutableList<HttpRequestData> = Collections.synchronizedList(mutableListOf())

        private val engine = MockEngine { requete ->
            requetes += requete
            repondre(requete)
        }
        val client: HttpClient = run {
            lateinit var c: HttpClient
            c = ApiClient.create(engine, "https://api.test/api/v1/", SessionManager(TokensEnMemoire()) { c })
            c
        }

        val repository = AmisRepository(AmisApi(client)) { maintenant }

        fun chemins() = requetes.map { "${it.method.value} ${it.url.encodedPath}" }
    }

    private fun MockRequestHandleScope.json(texte: String, statut: HttpStatusCode = HttpStatusCode.OK) =
        respond(texte, statut, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))

    private fun MockRequestHandleScope.vide() = respond("", HttpStatusCode.NoContent)

    private fun MockRequestHandleScope.probleme(statut: HttpStatusCode, code: String) =
        json("""{"title":"x","status":${statut.value},"code":"$code"}""", statut)

    private val avatarId = "0d9c1b6e-0000-4000-8000-000000000000"

    private val amisJson = """
        [{"id":1,"pseudo":"lina.b","name":"Lina","avatarMediaId":"$avatarId"},
         {"id":2,"pseudo":"tom.rando","name":null,"avatarMediaId":null}]
    """.trimIndent()

    private val demandesJson = """[{"id":3,"pseudo":"jules.surf","name":"  Jules ","avatarMediaId":null}]"""

    private val pinsJson = """
        [{"id":10,"owner":{"id":1,"pseudo":"lina.b"},"title":"Vieux pin","latitude":0,"longitude":0,
          "pinDate":"2026-12-01","visibility":"friends","createdAt":"2026-12-01T08:00:00Z","photos":[]},
         {"id":11,"owner":{"id":1,"pseudo":"lina.b"},"title":"Calanque d'En-Vau","latitude":0,"longitude":0,
          "pinDate":"2026-11-20","visibility":"friends","createdAt":"2026-12-12T10:00:00.123456Z",
          "photos":[{"id":"p","kind":"pin_photo","url":"https://s3.test/p.jpg","thumbnailUrl":"https://s3.test/p_t.jpg"}]}]
    """.trimIndent()

    private val mediaJson = """{"id":"$avatarId","kind":"avatar","url":"https://s3.test/a.jpg","thumbnailUrl":"https://s3.test/a_t.jpg"}"""

    private fun serveurComplet() = FauxServeur { requete ->
        when (requete.url.encodedPath) {
            "/api/v1/me/friends" -> json(amisJson)
            "/api/v1/me/friend-requests" -> json(demandesJson)
            "/api/v1/me/friends/pins" -> json(pinsJson)
            "/api/v1/media/$avatarId" -> json(mediaJson)
            else -> error("inattendu : ${requete.url}")
        }
    }

    // ─── Chargement ───

    @Test
    fun charger_mapsFriendsRequestsAvatarsAndLastActivity() = runBlocking {
        val serveur = serveurComplet()

        val resultat = serveur.repository.charger() as AmisResultat.Succes

        assertEquals(
            listOf(
                Ami(
                    id = "1", nom = "Lina", pseudo = "lina.b", avatar = "https://s3.test/a_t.jpg",
                    activite = ActiviteAmi(
                        texte = "Calanque d'En-Vau",
                        quand = instantEnMillis("2026-12-12T10:00:00.123Z")!!,
                        photo = "https://s3.test/p_t.jpg",
                    ),
                ),
                // Sans prénom : le pseudo sert de nom.
                Ami(id = "2", nom = "tom.rando", pseudo = "tom.rando"),
            ),
            resultat.amis,
        )
        assertEquals(listOf(DemandeAmi(id = "3", nom = "Jules", pseudo = "jules.surf")), resultat.demandes)
        assertEquals("Bearer access-1", serveur.requetes.first().headers[HttpHeaders.Authorization])
    }

    @Test
    fun charger_avatarUrlIsCached() = runBlocking {
        val serveur = serveurComplet()
        serveur.repository.charger()
        serveur.repository.charger()
        assertEquals(1, serveur.chemins().count { it == "GET /api/v1/media/$avatarId" })
    }

    @Test
    fun charger_pinsAndAvatarsFailing_stillShowsTheLists() = runBlocking {
        val serveur = FauxServeur { requete ->
            when (requete.url.encodedPath) {
                "/api/v1/me/friends" -> json(amisJson)
                "/api/v1/me/friend-requests" -> json("[]")
                else -> probleme(HttpStatusCode.InternalServerError, "internal_error")
            }
        }

        val resultat = serveur.repository.charger() as AmisResultat.Succes

        assertEquals(listOf(Ami("1", "Lina", "lina.b"), Ami("2", "tom.rando", "tom.rando")), resultat.amis)
    }

    @Test
    fun charger_requestsFailing_isAnError() = runBlocking {
        val serveur = FauxServeur { requete ->
            when (requete.url.encodedPath) {
                "/api/v1/me/friend-requests" -> probleme(HttpStatusCode.TooManyRequests, "rate_limited")
                else -> json("[]")
            }
        }
        assertEquals(AmisResultat.Echec(AmisErreur.TropDeRequetes), serveur.repository.charger())
    }

    @Test
    fun charger_sessionExpired() = runBlocking {
        val serveur = FauxServeur { probleme(HttpStatusCode.Unauthorized, "invalid_access_token") }
        assertEquals(AmisResultat.Echec(AmisErreur.SessionExpiree), serveur.repository.charger())
    }

    // ─── Recherche et envoi de demande ───

    @Test
    fun rechercher_sendsTheQueryAndMapsUsers() = runBlocking {
        val serveur = FauxServeur { json("""[{"id":5,"pseudo":"lise.v","name":"Lise"}]""") }

        val resultat = serveur.repository.rechercher("li")

        assertEquals(RechercheResultat.Succes(listOf(UtilisateurTrouve("5", "Lise", "lise.v"))), resultat)
        assertEquals("/api/v1/users/search", serveur.requetes.single().url.encodedPath)
        assertEquals("li", serveur.requetes.single().url.parameters["query"])
    }

    @Test
    fun envoyerDemande_sent() = runBlocking {
        val serveur = FauxServeur { json("""{"outcome":"SENT"}""", HttpStatusCode.Created) }
        assertEquals(EnvoiDemandeResultat.Envoyee, serveur.repository.envoyerDemande("5"))
        assertEquals(listOf("POST /api/v1/friend-requests/5"), serveur.chemins())
    }

    @Test
    fun envoyerDemande_theyHadAlreadyAskedMe_weAreFriends() = runBlocking {
        val serveur = FauxServeur { json("""{"outcome":"ACCEPTED"}""") }
        assertEquals(EnvoiDemandeResultat.DevenusAmis, serveur.repository.envoyerDemande("5"))
    }

    @Test
    fun envoyerDemande_conflicts() = runBlocking {
        val dejaEnvoyee = FauxServeur { probleme(HttpStatusCode.Conflict, "request_already_sent") }
        val dejaAmis = FauxServeur { probleme(HttpStatusCode.Conflict, "already_friends") }
        assertEquals(EnvoiDemandeResultat.DejaEnvoyee, dejaEnvoyee.repository.envoyerDemande("5"))
        assertEquals(EnvoiDemandeResultat.DejaAmis, dejaAmis.repository.envoyerDemande("5"))
    }

    @Test
    fun ajouterParPseudo_findsTheExactPseudoThenSends() = runBlocking {
        val serveur = FauxServeur { requete ->
            if (requete.url.encodedPath == "/api/v1/users/search") {
                json("""[{"id":4,"pseudo":"lina.bis"},{"id":1,"pseudo":"lina.b","name":"Lina"}]""")
            } else {
                json("""{"outcome":"SENT"}""", HttpStatusCode.Created)
            }
        }

        val (cible, resultat) = serveur.repository.ajouterParPseudo("@Lina.B ")

        assertEquals("lina.b", cible?.pseudo)
        assertEquals(EnvoiDemandeResultat.Envoyee, resultat)
        assertEquals("lina.b", serveur.requetes.first().url.parameters["query"])
        assertEquals("POST /api/v1/friend-requests/1", serveur.chemins().last())
    }

    @Test
    fun ajouterParPseudo_unknownPseudo_sendsNothing() = runBlocking {
        val serveur = FauxServeur { json("""[{"id":4,"pseudo":"lina.bis"}]""") }
        assertEquals(null to EnvoiDemandeResultat.PseudoInconnu, serveur.repository.ajouterParPseudo("lina.b"))
        assertEquals(1, serveur.requetes.size)
    }

    @Test
    fun ajouterParPseudo_invalidPseudo_callsNothing() = runBlocking {
        val serveur = FauxServeur { error("aucun appel attendu") }
        assertEquals(null to EnvoiDemandeResultat.PseudoInconnu, serveur.repository.ajouterParPseudo("Lina B!"))
        assertTrue(serveur.requetes.isEmpty())
    }

    // ─── Accepter, refuser, retirer ───

    @Test
    fun actions_useTheBackRoutes() = runBlocking {
        val serveur = FauxServeur { vide() }

        assertNull(serveur.repository.accepter("3"))
        assertNull(serveur.repository.refuser("3"))
        assertNull(serveur.repository.retirer("1"))

        assertEquals(
            listOf(
                "POST /api/v1/me/friend-requests/3/accept",
                "POST /api/v1/me/friend-requests/3",
                "POST /api/v1/me/friends/1",
            ),
            serveur.chemins(),
        )
    }

    @Test
    fun action_alreadyHandledElsewhere_isNotFound() = runBlocking {
        val serveur = FauxServeur { probleme(HttpStatusCode.NotFound, "request_not_found") }
        assertEquals(AmisErreur.Introuvable, serveur.repository.accepter("3"))
    }

    // ─── Profil public ───

    private val profilJson = """
        {"name":"Lina","pseudo":"lina.b","surname":"Bernard","avatarMediaId":"https://s3.test/a.jpg","bannerMediaId":null}
    """.trimIndent()

    @Test
    fun profilPublic_mapsTheFields() = runBlocking {
        val serveur = FauxServeur { json(profilJson) }

        val resultat = serveur.repository.profilPublic("lina.b")

        assertEquals(
            ProfilPublicResultat.Succes(
                ProfilPublic(pseudo = "lina.b", prenom = "Lina", nom = "Bernard", avatar = "https://s3.test/a.jpg"),
            ),
            resultat,
        )
        assertEquals("GET /api/v1/users/lina.b", serveur.chemins().single())
    }

    @Test
    fun profilPublic_isCachedForHalfAnHour() = runBlocking {
        val serveur = FauxServeur { json(profilJson) }

        serveur.repository.profilPublic("lina.b")
        serveur.maintenant += 29 * 60 * 1000L
        serveur.repository.profilPublic("Lina.B")
        assertEquals(1, serveur.requetes.size)

        serveur.maintenant += 2 * 60 * 1000L
        serveur.repository.profilPublic("lina.b")
        assertEquals(2, serveur.requetes.size)
    }

    @Test
    fun profilPublic_errors() = runBlocking {
        val introuvable = FauxServeur { probleme(HttpStatusCode.NotFound, "profile not found") }
        val limite = FauxServeur { probleme(HttpStatusCode.TooManyRequests, "rate_limited") }
        assertEquals(ProfilPublicResultat.Echec(AmisErreur.Introuvable), introuvable.repository.profilPublic("x.y"))
        assertEquals(ProfilPublicResultat.Echec(AmisErreur.TropDeRequetes), limite.repository.profilPublic("x.y"))
    }

    @Test
    fun apercu_comesFromTheLastFriendList() = runBlocking {
        val serveur = serveurComplet()
        assertNull(serveur.repository.apercu("lina.b"))

        serveur.repository.charger()

        assertEquals(
            ProfilPublic(pseudo = "lina.b", prenom = "Lina", avatar = "https://s3.test/a_t.jpg"),
            serveur.repository.apercu("lina.b"),
        )
        // Sans prénom : pas de prénom inventé à partir du pseudo.
        assertEquals(ProfilPublic(pseudo = "tom.rando"), serveur.repository.apercu("tom.rando"))
    }

    // ─── Logique pure ───

    @Test
    fun requeteRecherche_followsTheBackRules() {
        assertEquals(RequeteRecherche.Vide, requeteRecherche("  @ "))
        assertEquals(RequeteRecherche.TropCourte, requeteRecherche("l"))
        assertEquals(RequeteRecherche.Valide("lina.b"), requeteRecherche(" @Lina.B "))
        assertEquals(RequeteRecherche.Valide("li_"), requeteRecherche("li_"))
        assertEquals(RequeteRecherche.Invalide, requeteRecherche("lina b"))
        assertEquals(RequeteRecherche.Invalide, requeteRecherche("léa"))
        assertEquals(RequeteRecherche.Invalide, requeteRecherche("a".repeat(31)))
        assertEquals(RequeteRecherche.Valide("a".repeat(30)), requeteRecherche("a".repeat(30)))
    }

    @Test
    fun instantEnMillis_readsTheBackFormat() {
        assertEquals(0L, instantEnMillis("1970-01-01T00:00:00Z"))
        assertEquals(1_765_620_000_123L, instantEnMillis("2025-12-13T10:00:00.123456Z"))
        assertEquals(1_765_620_000_000L, instantEnMillis("2025-12-13T11:00:00+01:00"))
        assertEquals(1_765_620_000_000L, instantEnMillis("2025-12-13T10:00Z"))
        assertNull(instantEnMillis("hier"))
    }
}
