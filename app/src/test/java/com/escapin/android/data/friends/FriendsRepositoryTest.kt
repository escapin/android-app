package com.escapin.android.data.friends

import com.escapin.android.data.auth.InMemoryTokenStorage
import com.escapin.android.data.auth.SessionManager
import com.escapin.android.data.local.FakeFriendDao
import com.escapin.android.data.model.Friend
import com.escapin.android.data.model.FriendActivity
import com.escapin.android.data.model.FriendRequest
import com.escapin.android.data.model.PublicProfile
import com.escapin.android.data.model.UserFound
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
 * Tests the friends ↔ backend link without phone or server: a fake server ([MockEngine])
 * answers like the backend (routes of `FriendListRoutes` and `GET /users/{pseudo}`).
 */
class FriendsRepositoryTest {

    private class FakeServer(
        var now: Long = 1_000_000L,
        val reply: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ) {
        // The load() calls run in parallel: synchronized list
        val requests: MutableList<HttpRequestData> = Collections.synchronizedList(mutableListOf())

        private val engine = MockEngine { request ->
            requests += request
            reply(request)
        }
        val client: HttpClient = run {
            lateinit var c: HttpClient
            c = ApiClient.create(engine, "https://api.test/api/v1/", SessionManager(InMemoryTokenStorage()) { c })
            c
        }

        val cache = FakeFriendDao()
        val repository = FriendsRepository(FriendsApi(client), cache) { now }

        fun paths() = requests.map { "${it.method.value} ${it.url.encodedPath}" }
    }

    private fun MockRequestHandleScope.json(text: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(text, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))

    private fun MockRequestHandleScope.empty() = respond("", HttpStatusCode.NoContent)

    private fun MockRequestHandleScope.problem(status: HttpStatusCode, code: String) =
        json("""{"title":"x","status":${status.value},"code":"$code"}""", status)

    private val avatarId = "0d9c1b6e-0000-4000-8000-000000000000"

    private val friendsJson = """
        [{"id":1,"pseudo":"lina.b","name":"Lina","avatarMediaId":"$avatarId"},
         {"id":2,"pseudo":"tom.rando","name":null,"avatarMediaId":null}]
    """.trimIndent()

    private val requestsJson = """[{"id":3,"pseudo":"jules.surf","name":"  Jules ","avatarMediaId":null}]"""

    private val pinsJson = """
        [{"id":10,"owner":{"id":1,"pseudo":"lina.b"},"title":"Vieux pin","latitude":0,"longitude":0,
          "pinDate":"2026-12-01","visibility":"friends","createdAt":"2026-12-01T08:00:00Z","photos":[]},
         {"id":11,"owner":{"id":1,"pseudo":"lina.b"},"title":"Calanque d'En-Vau","latitude":0,"longitude":0,
          "pinDate":"2026-11-20","visibility":"friends","createdAt":"2026-12-12T10:00:00.123456Z",
          "photos":[{"id":"p","kind":"pin_photo","url":"https://s3.test/p.jpg","thumbnailUrl":"https://s3.test/p_t.jpg"}]}]
    """.trimIndent()

    private val mediaJson = """{"id":"$avatarId","kind":"avatar","url":"https://s3.test/a.jpg","thumbnailUrl":"https://s3.test/a_t.jpg"}"""

    private fun fullServer() = FakeServer { request ->
        when (request.url.encodedPath) {
            "/api/v1/me/friends" -> json(friendsJson)
            "/api/v1/me/friend-requests" -> json(requestsJson)
            "/api/v1/me/friends/pins" -> json(pinsJson)
            "/api/v1/media/$avatarId" -> json(mediaJson)
            else -> error("unexpected: ${request.url}")
        }
    }

    // Loading

    @Test
    fun load_mapsFriendsRequestsAvatarsAndLastActivity() = runBlocking {
        val server = fullServer()

        val result = server.repository.load() as FriendsResult.Success

        assertEquals(
            listOf(
                Friend(
                    id = "1", name = "Lina", username = "lina.b", avatar = "https://s3.test/a_t.jpg",
                    activity = FriendActivity(
                        text = "Calanque d'En-Vau",
                        time = instantMillis("2026-12-12T10:00:00.123Z")!!,
                        photo = "https://s3.test/p_t.jpg",
                    ),
                ),
                // No first name: the username is used as the name
                Friend(id = "2", name = "tom.rando", username = "tom.rando"),
            ),
            result.friends,
        )
        assertEquals(listOf(FriendRequest(id = "3", name = "Jules", username = "jules.surf")), result.requests)
        assertEquals("Bearer access-1", server.requests.first().headers[HttpHeaders.Authorization])
    }

    @Test
    fun load_avatarUrlIsCached() = runBlocking {
        val server = fullServer()
        server.repository.load()
        server.repository.load()
        assertEquals(1, server.paths().count { it == "GET /api/v1/media/$avatarId" })
    }

    @Test
    fun load_pinsAndAvatarsFailing_stillShowsTheLists() = runBlocking {
        val server = FakeServer { request ->
            when (request.url.encodedPath) {
                "/api/v1/me/friends" -> json(friendsJson)
                "/api/v1/me/friend-requests" -> json("[]")
                else -> problem(HttpStatusCode.InternalServerError, "internal_error")
            }
        }

        val result = server.repository.load() as FriendsResult.Success

        assertEquals(listOf(Friend("1", "Lina", "lina.b"), Friend("2", "tom.rando", "tom.rando")), result.friends)
    }

    @Test
    fun load_requestsFailing_isAnError() = runBlocking {
        val server = FakeServer { request ->
            when (request.url.encodedPath) {
                "/api/v1/me/friend-requests" -> problem(HttpStatusCode.TooManyRequests, "rate_limited")
                else -> json("[]")
            }
        }
        assertEquals(FriendsResult.Failed(FriendsError.TooManyRequests), server.repository.load())
    }

    @Test
    fun load_sessionExpired() = runBlocking {
        val server = FakeServer { problem(HttpStatusCode.Unauthorized, "invalid_access_token") }
        assertEquals(FriendsResult.Failed(FriendsError.SessionExpired), server.repository.load())
    }

    // Search and friend request

    @Test
    fun runSearch_sendsTheQueryAndMapsUsers() = runBlocking {
        val server = FakeServer { json("""[{"id":5,"pseudo":"lise.v","name":"Lise"}]""") }

        val result = server.repository.runSearch("li")

        assertEquals(SearchResult.Success(listOf(UserFound("5", "Lise", "lise.v"))), result)
        assertEquals("/api/v1/users/search", server.requests.single().url.encodedPath)
        assertEquals("li", server.requests.single().url.parameters["query"])
    }

    @Test
    fun sendRequest_sent() = runBlocking {
        val server = FakeServer { json("""{"outcome":"SENT"}""", HttpStatusCode.Created) }
        assertEquals(SendRequestResult.Sent, server.repository.sendRequest("5"))
        assertEquals(listOf("POST /api/v1/friend-requests/5"), server.paths())
    }

    @Test
    fun sendRequest_theyHadAlreadyAskedMe_weAreFriends() = runBlocking {
        val server = FakeServer { json("""{"outcome":"ACCEPTED"}""") }
        assertEquals(SendRequestResult.BecameFriends, server.repository.sendRequest("5"))
    }

    @Test
    fun sendRequest_conflicts() = runBlocking {
        val alreadySent = FakeServer { problem(HttpStatusCode.Conflict, "request_already_sent") }
        val alreadyFriends = FakeServer { problem(HttpStatusCode.Conflict, "already_friends") }
        assertEquals(SendRequestResult.AlreadySent, alreadySent.repository.sendRequest("5"))
        assertEquals(SendRequestResult.AlreadyFriends, alreadyFriends.repository.sendRequest("5"))
    }

    @Test
    fun addByUsername_findsTheExactUsernameThenSends() = runBlocking {
        val server = FakeServer { request ->
            if (request.url.encodedPath == "/api/v1/users/search") {
                json("""[{"id":4,"pseudo":"lina.bis"},{"id":1,"pseudo":"lina.b","name":"Lina"}]""")
            } else {
                json("""{"outcome":"SENT"}""", HttpStatusCode.Created)
            }
        }

        val (target, result) = server.repository.addByUsername("@Lina.B ")

        assertEquals("lina.b", target?.username)
        assertEquals(SendRequestResult.Sent, result)
        assertEquals("lina.b", server.requests.first().url.parameters["query"])
        assertEquals("POST /api/v1/friend-requests/1", server.paths().last())
    }

    @Test
    fun addByUsername_unknownUsername_sendsNothing() = runBlocking {
        val server = FakeServer { json("""[{"id":4,"pseudo":"lina.bis"}]""") }
        assertEquals(null to SendRequestResult.UnknownUsername, server.repository.addByUsername("lina.b"))
        assertEquals(1, server.requests.size)
    }

    @Test
    fun addByUsername_invalidUsername_callsNothing() = runBlocking {
        val server = FakeServer { error("no call expected") }
        assertEquals(null to SendRequestResult.UnknownUsername, server.repository.addByUsername("Lina B!"))
        assertTrue(server.requests.isEmpty())
    }

    // Accept, decline, remove

    @Test
    fun actions_useTheBackendRoutes() = runBlocking {
        val server = FakeServer { empty() }

        assertNull(server.repository.accept("3"))
        assertNull(server.repository.decline("3"))
        assertNull(server.repository.remove("1"))

        assertEquals(
            listOf(
                "POST /api/v1/me/friend-requests/3/accept",
                "POST /api/v1/me/friend-requests/3",
                "POST /api/v1/me/friends/1",
            ),
            server.paths(),
        )
    }

    @Test
    fun action_alreadyHandledElsewhere_isNotFound() = runBlocking {
        val server = FakeServer { problem(HttpStatusCode.NotFound, "request_not_found") }
        assertEquals(FriendsError.NotFound, server.repository.accept("3"))
    }

    // Public profile

    private val profileJson = """
        {"name":"Lina","pseudo":"lina.b","surname":"Bernard","avatarMediaId":"https://s3.test/a.jpg","bannerMediaId":null}
    """.trimIndent()

    @Test
    fun publicProfile_mapsTheFields() = runBlocking {
        val server = FakeServer { json(profileJson) }

        val result = server.repository.publicProfile("lina.b")

        assertEquals(
            PublicProfileResult.Success(
                PublicProfile(username = "lina.b", firstName = "Lina", lastName = "Bernard", avatar = "https://s3.test/a.jpg"),
            ),
            result,
        )
        assertEquals("GET /api/v1/users/lina.b", server.paths().single())
    }

    @Test
    fun publicProfile_isCachedForHalfAnHour() = runBlocking {
        val server = FakeServer { json(profileJson) }

        server.repository.publicProfile("lina.b")
        server.now += 29 * 60 * 1000L
        server.repository.publicProfile("Lina.B")
        assertEquals(1, server.requests.size)

        server.now += 2 * 60 * 1000L
        server.repository.publicProfile("lina.b")
        assertEquals(2, server.requests.size)
    }

    @Test
    fun publicProfile_errors() = runBlocking {
        val notFound = FakeServer { problem(HttpStatusCode.NotFound, "profile not found") }
        val limited = FakeServer { problem(HttpStatusCode.TooManyRequests, "rate_limited") }
        assertEquals(PublicProfileResult.Failed(FriendsError.NotFound), notFound.repository.publicProfile("x.y"))
        assertEquals(PublicProfileResult.Failed(FriendsError.TooManyRequests), limited.repository.publicProfile("x.y"))
    }

    @Test
    fun cached_comesFromTheLastFriendList() = runBlocking {
        val server = fullServer()
        assertNull(server.repository.cached("lina.b"))

        server.repository.load()

        assertEquals(
            PublicProfile(username = "lina.b", firstName = "Lina", avatar = "https://s3.test/a_t.jpg"),
            server.repository.cached("lina.b"),
        )
        // No first name: none made up from the username
        assertEquals(PublicProfile(username = "tom.rando"), server.repository.cached("tom.rando"))
    }

    // Pure logic

    @Test
    fun searchQuery_followsTheBackendRules() {
        assertEquals(SearchQuery.Empty, searchQuery("  @ "))
        assertEquals(SearchQuery.TooShort, searchQuery("l"))
        assertEquals(SearchQuery.Valid("lina.b"), searchQuery(" @Lina.B "))
        assertEquals(SearchQuery.Valid("li_"), searchQuery("li_"))
        assertEquals(SearchQuery.Invalid, searchQuery("lina b"))
        assertEquals(SearchQuery.Invalid, searchQuery("léa"))
        assertEquals(SearchQuery.Invalid, searchQuery("a".repeat(31)))
        assertEquals(SearchQuery.Valid("a".repeat(30)), searchQuery("a".repeat(30)))
    }

    @Test
    fun instantMillis_readsTheBackendFormat() {
        assertEquals(0L, instantMillis("1970-01-01T00:00:00Z"))
        assertEquals(1_765_620_000_123L, instantMillis("2025-12-13T10:00:00.123456Z"))
        assertEquals(1_765_620_000_000L, instantMillis("2025-12-13T11:00:00+01:00"))
        assertEquals(1_765_620_000_000L, instantMillis("2025-12-13T10:00Z"))
        assertNull(instantMillis("hier"))
    }

    // Local database

    @Test
    fun load_savesLists_aNewRepositoryGivesThemBack() = runBlocking {
        val server = fullServer()
        val loaded = server.repository.load() as FriendsResult.Success

        // Same database after an app restart: nothing in memory anymore
        val restarted = FriendsRepository(FriendsApi(server.client), server.cache)

        assertEquals(loaded, restarted.cachedLists())
        assertEquals("lina.b", restarted.cached("lina.b")?.username)
    }

    @Test
    fun cachedLists_nothingSaved_isNull() = runBlocking {
        assertNull(fullServer().repository.cachedLists())
    }

    @Test
    fun saveLists_replacesTheSavedLists() = runBlocking {
        val server = fullServer()
        val loaded = server.repository.load() as FriendsResult.Success

        server.repository.saveLists(loaded.friends.drop(1), emptyList())

        assertEquals(FriendsResult.Success(loaded.friends.drop(1), emptyList()), server.repository.cachedLists())
    }
}
