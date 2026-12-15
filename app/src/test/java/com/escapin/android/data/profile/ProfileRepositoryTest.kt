package com.escapin.android.data.profile

import com.escapin.android.data.auth.InMemoryTokenStorage
import com.escapin.android.data.auth.LoginBody
import com.escapin.android.data.auth.SessionManager
import com.escapin.android.data.local.FakeProfileDao
import com.escapin.android.data.model.Profile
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
 * Tests the profile ↔ backend link without phone or server: a fake server ([MockEngine])
 * answers like the backend and records the requests it gets.
 */
class ProfileRepositoryTest {

    private class FakeServer(
        val tokens: InMemoryTokenStorage = InMemoryTokenStorage(),
        val image: ImageToUpload? = ImageToUpload(byteArrayOf(1, 2, 3), "image/jpeg", "photo.jpg"),
        val reply: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ) {
        val requests = mutableListOf<HttpRequestData>()
        val bodies = mutableListOf<String>()

        private val engine = MockEngine { request ->
            requests += request
            bodies += (request.body as? OutgoingContent.ByteArrayContent)?.bytes()?.decodeToString().orEmpty()
            reply(request)
        }
        // Like in EscapinApp: the session needs the client, and the client needs the session
        val client: HttpClient = run {
            lateinit var c: HttpClient
            c = ApiClient.create(engine, "https://api.test/api/v1/", SessionManager(tokens) { c })
            c
        }

        val cache = FakeProfileDao()
        val repository = ProfileRepository(ProfileApi(client), { image }, cache)

        fun paths() = requests.map { "${it.method.value} ${it.url.encodedPath}" }
    }

    private fun MockRequestHandleScope.json(text: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(text, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))

    private val profileJson = """
        {"id":42,"email":"tamara@escapin.be","name":"Tamara","pseudo":"tamara.andorine","surname":"Andorine",
         "homeCity":"Bruxelles","avatarMediaId":"https://s3.test/avatar.jpg","bannerMediaId":null}
    """.trimIndent()

    private val shownProfile = Profile(
        id = "42", username = "tamara.andorine", firstName = "Tamara", lastName = "Andorine",
        email = "tamara@escapin.be", city = "Bruxelles", avatar = "https://s3.test/avatar.jpg", friendCount = 2,
    )

    // Loading

    @Test
    fun load_mapsBackendFieldsAndCountsFriends() = runBlocking {
        val server = FakeServer { request ->
            when (request.url.encodedPath) {
                "/api/v1/users/me" -> json(profileJson)
                "/api/v1/me/friends" -> json("""[{"id":1,"pseudo":"a","name":null},{"id":2,"pseudo":"b"}]""")
                "/api/v1/me/pins" -> json("[]")
                else -> error("unexpected: ${request.url}")
            }
        }

        val result = server.repository.load() as ProfileResult.Success

        assertEquals(shownProfile, result.profile)
        assertEquals("Bearer access-1", server.requests.first().headers[HttpHeaders.Authorization])
    }

    @Test
    fun load_mediaIdInsteadOfUrl_asksForTheUrl() = runBlocking {
        val server = FakeServer { request ->
            when (request.url.encodedPath) {
                "/api/v1/users/me" -> json("""{"id":42,"pseudo":"t","bannerMediaId":"0d9c1b6e-0000-4000-8000-000000000000"}""")
                "/api/v1/media/0d9c1b6e-0000-4000-8000-000000000000" ->
                    json("""{"id":"0d9c1b6e-0000-4000-8000-000000000000","kind":"banner","url":"https://s3.test/b.jpg"}""")
                else -> json("[]")
            }
        }

        val profile = (server.repository.load() as ProfileResult.Success).profile

        assertEquals("https://s3.test/b.jpg", profile.banner)
        assertNull(profile.avatar)
    }

    @Test
    fun load_friendsFailing_stillShowsProfile() = runBlocking {
        val server = FakeServer { request ->
            if (request.url.encodedPath == "/api/v1/users/me") json(profileJson)
            else json("{}", HttpStatusCode.InternalServerError)
        }

        val profile = (server.repository.load() as ProfileResult.Success).profile

        assertEquals(0, profile.friendCount)
    }

    @Test
    fun load_countsPinsAndCountries_mostVisitedFirst() = runBlocking {
        fun pin(id: Int, country: String?) = """
            {"id":$id,"owner":{"id":42,"pseudo":"t"},"title":"x","countryCode":${country?.let { "\"$it\"" }},
             "latitude":0,"longitude":0,"pinDate":"2026-08-12","visibility":"friends","createdAt":"2026-08-12T18:00:00Z"}
        """.trimIndent()
        val server = FakeServer { request ->
            when (request.url.encodedPath) {
                "/api/v1/users/me" -> json(profileJson)
                "/api/v1/me/pins" -> json("[${pin(1, "pt")},${pin(2, "gr")},${pin(3, "GR")},${pin(4, null)}]")
                else -> json("[]")
            }
        }

        val profile = (server.repository.load() as ProfileResult.Success).profile

        assertEquals(4, profile.pinCount)
        assertEquals(listOf("Grèce", "Portugal"), profile.countries)
    }

    @Test
    fun load_pinsFailing_stillShowsProfile() = runBlocking {
        val server = FakeServer { request ->
            when (request.url.encodedPath) {
                "/api/v1/users/me" -> json(profileJson)
                "/api/v1/me/pins" -> json("{}", HttpStatusCode.InternalServerError)
                else -> json("[]")
            }
        }

        val profile = (server.repository.load() as ProfileResult.Success).profile

        assertEquals(0, profile.pinCount)
        assertEquals(emptyList<String>(), profile.countries)
    }

    @Test
    fun load_serverError() = runBlocking {
        val server = FakeServer { json("""{"status":500,"title":"x"}""", HttpStatusCode.InternalServerError) }
        assertEquals(ProfileResult.Failed(ProfileError.Server), server.repository.load())
    }

    // Token

    @Test
    fun expiredToken_isRefreshedBeforeTheCall() = runBlocking {
        val tokens = InMemoryTokenStorage(expired = true)
        val server = FakeServer(tokens) { request ->
            when (request.url.encodedPath) {
                "/api/v1/sessions/refresh" -> json("""{"accessToken":"access-2","refreshToken":"refresh-2","expiresIn":900}""")
                "/api/v1/users/me" -> json(profileJson)
                else -> json("[]")
            }
        }

        server.repository.load()

        assertEquals("POST /api/v1/sessions/refresh", server.paths().first())
        assertNull(server.requests.first().headers[HttpHeaders.Authorization])
        assertTrue(server.bodies.first().contains("\"refreshToken\":\"refresh-1\""))
        assertEquals("Bearer access-2", server.requests[1].headers[HttpHeaders.Authorization])
        assertEquals("refresh-2", tokens.refresh)
    }

    @Test
    fun rejectedToken_isRefreshedAndRequestRetriedOnce() = runBlocking {
        val server = FakeServer { request ->
            val token = request.headers[HttpHeaders.Authorization]
            when {
                request.url.encodedPath == "/api/v1/sessions/refresh" ->
                    json("""{"accessToken":"access-2","refreshToken":"refresh-2","expiresIn":900}""")
                token == "Bearer access-1" -> json("""{"status":401,"code":"invalid_access_token"}""", HttpStatusCode.Unauthorized)
                request.url.encodedPath == "/api/v1/users/me" -> json(profileJson)
                else -> json("[]")
            }
        }

        val result = server.repository.load()

        assertTrue(result is ProfileResult.Success)
        assertEquals(
            listOf(
                "GET /api/v1/users/me",
                "POST /api/v1/sessions/refresh",
                "GET /api/v1/users/me",
                "GET /api/v1/me/friends",
                "GET /api/v1/me/pins",
            ),
            server.paths(),
        )
    }

    @Test
    fun refreshRefused_sessionExpiredAndTokensCleared() = runBlocking {
        val tokens = InMemoryTokenStorage(expired = true)
        val server = FakeServer(tokens) {
            json("""{"status":401,"code":"INVALID_REFRESH_TOKEN"}""", HttpStatusCode.Unauthorized)
        }

        assertEquals(ProfileResult.Failed(ProfileError.SessionExpired), server.repository.load())
        assertNull(tokens.refresh)
    }

    @Test
    fun wrongPassword401_onLogin_noRefreshNoRetry() = runBlocking {
        val server = FakeServer { json("""{"status":401,"code":"invalid_credentials"}""", HttpStatusCode.Unauthorized) }

        val response = server.client.post("sessions") { setBody(LoginBody("a@b.be", "wrong")) }

        assertEquals(HttpStatusCode.Unauthorized, response.status)
        assertEquals(listOf("POST /api/v1/sessions"), server.paths())
        assertNull(server.requests.single().headers[HttpHeaders.Authorization])
    }

    // Saving

    @Test
    fun save_nothingChanged_noCall() = runBlocking {
        val server = FakeServer { error("no call expected") }

        val result = server.repository.save(shownProfile, shownProfile.copy(city = " Bruxelles "))

        assertEquals(ProfileResult.Success(shownProfile), result)
        assertTrue(server.requests.isEmpty())
    }

    @Test
    fun save_sendsOnlyChangedFields_keepsFriendCount() = runBlocking {
        val server = FakeServer { request ->
            assertEquals(HttpMethod.Patch, request.method)
            json(profileJson.replace("Bruxelles", "Liège"))
        }

        val result = server.repository.save(shownProfile, shownProfile.copy(city = "Liège"))

        assertEquals(listOf("PATCH /api/v1/users/me/change-data"), server.paths())
        assertEquals("""{"homeCity":"Liège"}""", server.bodies.single())
        val profile = (result as ProfileResult.Success).profile
        assertEquals("Liège", profile.city)
        assertEquals(2, profile.friendCount)
    }

    @Test
    fun save_newUsername_checksAvailabilityFirst() = runBlocking {
        val server = FakeServer { request ->
            when (request.url.encodedPath) {
                "/api/v1/pseudo-availability" -> json("""{"pseudo":"tam","available":false}""")
                else -> error("must not save a taken username")
            }
        }

        val result = server.repository.save(shownProfile, shownProfile.copy(username = "tam"))

        assertEquals(ProfileResult.Failed(ProfileError.UsernameTaken), result)
        assertEquals("tam", server.requests.single().url.parameters["pseudo"])
    }

    @Test
    fun save_invalidUsername_noCall() = runBlocking {
        val server = FakeServer { error("no call expected") }
        val result = server.repository.save(shownProfile, shownProfile.copy(username = "Tamara-A"))
        assertEquals(ProfileResult.Failed(ProfileError.InvalidUsername), result)
    }

    @Test
    fun save_newAvatar_uploadsThenPatchesWithMediaId() = runBlocking {
        val server = FakeServer { request ->
            when (request.url.encodedPath) {
                "/api/v1/media" -> json(
                    """{"id":"11111111-2222-4333-8444-555555555555","kind":"avatar","url":"https://s3.test/new.jpg"}""",
                    HttpStatusCode.Created,
                )
                else -> json(profileJson.replace("https://s3.test/avatar.jpg", "https://s3.test/new.jpg"))
            }
        }

        val result = server.repository.save(shownProfile, shownProfile.copy(avatar = "content://media/picker/1"))

        assertEquals(listOf("POST /api/v1/media", "PATCH /api/v1/users/me/change-data"), server.paths())
        val upload = server.requests.first().body
        assertTrue(upload.contentType.toString().startsWith("multipart/form-data"))
        assertEquals("""{"avatarMediaId":"11111111-2222-4333-8444-555555555555"}""", server.bodies[1])
        assertEquals("https://s3.test/new.jpg", (result as ProfileResult.Success).profile.avatar)
    }

    @Test
    fun save_unreadableImage() = runBlocking {
        val server = FakeServer(image = null) { error("no call expected") }
        val result = server.repository.save(shownProfile, shownProfile.copy(banner = "content://x"))
        assertEquals(ProfileResult.Failed(ProfileError.ImageUnreadable), result)
    }

    @Test
    fun save_emailTaken_backendAnswers500() = runBlocking {
        val server = FakeServer { json("""{"status":500}""", HttpStatusCode.InternalServerError) }
        val result = server.repository.save(shownProfile, shownProfile.copy(email = "Autre@Escapin.be "))
        assertEquals(ProfileResult.Failed(ProfileError.EmailMaybeTaken), result)
        assertEquals("""{"email":"autre@escapin.be"}""", server.bodies.single())
    }

    @Test
    fun save_rateLimited() = runBlocking {
        val server = FakeServer { json("""{"status":429,"code":"rate_limited"}""", HttpStatusCode.TooManyRequests) }
        val result = server.repository.save(shownProfile, shownProfile.copy(firstName = "Tam"))
        assertEquals(ProfileResult.Failed(ProfileError.TooManyRequests), result)
    }

    // Pure functions

    @Test
    fun changedText_onlyDifferences() {
        val body = changedText(shownProfile, shownProfile.copy(firstName = " Tam ", lastName = "Andorine", city = ""))
        assertEquals(UpdateProfileBody(name = "Tam", homeCity = ""), body)
        assertFalse(body.isEmpty)
        assertTrue(changedText(shownProfile, shownProfile).isEmpty)
    }

    @Test
    fun isNewImage_onlyPhoneImages() {
        assertTrue(isNewImage("content://media/picker/1"))
        assertFalse(isNewImage("https://s3.test/avatar.jpg"))
        assertFalse(isNewImage(null))
    }

    // Local database

    @Test
    fun load_savesProfile_cachedGivesItBack() = runBlocking {
        val server = FakeServer { request ->
            when (request.url.encodedPath) {
                "/api/v1/users/me" -> json(profileJson)
                "/api/v1/me/friends" -> json("""[{"id":1,"pseudo":"a","name":null},{"id":2,"pseudo":"b"}]""")
                "/api/v1/me/pins" -> json("[]")
                else -> error("unexpected: ${request.url}")
            }
        }

        server.repository.load()

        assertEquals(shownProfile, server.repository.cached())
    }

    @Test
    fun load_failing_keepsTheSavedProfile() = runBlocking {
        var failing = false
        val server = FakeServer { request ->
            when {
                failing -> json("{}", HttpStatusCode.InternalServerError)
                request.url.encodedPath == "/api/v1/users/me" -> json(profileJson)
                else -> json("[]")
            }
        }
        server.repository.load()
        failing = true

        assertEquals(ProfileResult.Failed(ProfileError.Server), server.repository.load())
        assertEquals("tamara.andorine", server.repository.cached()?.username)
    }

    @Test
    fun cached_nothingSaved_isNull() = runBlocking {
        assertNull(FakeServer { json("{}") }.repository.cached())
    }
}
