package com.escapin.android.data.memory

import com.escapin.android.data.auth.InMemoryTokenStorage
import com.escapin.android.data.auth.SessionManager
import com.escapin.android.data.local.FakePinDao
import com.escapin.android.data.model.Memory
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
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tests the memories ↔ backend link without phone or server: a fake server ([MockEngine])
 * answers like the backend (JSON copied from `features/pins/PinDto.kt`).
 */
class MemoryRepositoryTest {

    private class FakeServer(val reply: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) {
        val requests = mutableListOf<HttpRequestData>()
        private val engine = MockEngine { request ->
            requests += request
            reply(request)
        }
        val client: HttpClient = run {
            lateinit var c: HttpClient
            c = ApiClient.create(engine, "https://api.test/api/v1/", SessionManager(InMemoryTokenStorage()) { c })
            c
        }
        val cache = FakePinDao()
        val repository = MemoryRepository(MemoryApi(client), cache)
        fun paths() = requests.map { "${it.method.value} ${it.url.encodedPath}" }
    }

    private fun MockRequestHandleScope.json(text: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(text, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))

    private val santorini = """
        {"id":7,"owner":{"id":42,"pseudo":"tamara","name":"Tamara","avatarMediaId":null},
         "title":"Mer remplie d'eau","description":"Une mer chaude.","place":"Santorin, Grèce","countryCode":"gr",
         "latitude":36.39,"longitude":25.46,"pinDate":"2026-08-12","visibility":"friends","favorite":true,
         "createdAt":"2026-08-12T18:00:00Z",
         "participants":[{"id":3,"pseudo":"carine.l","name":"Carine","avatarMediaId":null},
                         {"id":4,"pseudo":"jules","name":null,"avatarMediaId":null}],
         "photos":[{"id":"a","kind":"pin_photo","url":"https://s3.test/1.jpg","thumbnailUrl":"https://s3.test/1-t.jpg","width":800,"height":600,"expiresAt":"2026-12-13T17:00:00Z"},
                   {"id":"b","kind":"pin_photo","url":"https://s3.test/2.jpg","thumbnailUrl":null,"width":800,"height":600,"expiresAt":"2026-12-13T17:00:00Z"}]}
    """.trimIndent()

    private val bare = """
        {"id":8,"owner":{"id":42,"pseudo":"tamara","name":"Tamara","avatarMediaId":null},
         "title":"Pause","description":null,"place":null,"countryCode":null,"latitude":50.4,"longitude":4.4,
         "pinDate":"2026-07-01","visibility":"private","favorite":false,"createdAt":"2026-07-01T10:00:00Z",
         "participants":[],"photos":[]}
    """.trimIndent()

    @Test
    fun load_mapsPinsToMemories_inBackendOrder() = runBlocking {
        val server = FakeServer { json("[$santorini,$bare]") }

        val memories = (server.repository.load() as MemoryResult.Success).memories

        assertEquals(listOf("7", "8"), memories.map { it.id })
        assertEquals(
            Memory(
                id = "7",
                title = "Mer remplie d'eau",
                place = "Santorin, Grèce",
                date = "2026-08-12",
                withWho = listOf("Carine", "jules"),
                description = "Une mer chaude.",
                cover = "https://s3.test/1.jpg",
                photos = listOf("https://s3.test/2.jpg"),
                favorite = true,
            ),
            memories.first(),
        )
        assertEquals(listOf("GET /api/v1/me/pins"), server.paths())
        assertEquals("Bearer access-1", server.requests.first().headers[HttpHeaders.Authorization])
    }

    @Test
    fun load_pinWithoutOptionalFields_givesEmptyTexts() = runBlocking {
        val server = FakeServer { json("[$bare]") }

        val memory = (server.repository.load() as MemoryResult.Success).memories.single()

        assertEquals("", memory.place)
        assertEquals("", memory.description)
        assertEquals("", memory.cover)
        assertEquals(emptyList<String>(), memory.photos)
        assertEquals(emptyList<String>(), memory.withWho)
    }

    @Test
    fun load_noPinsAtAll_isEmptyList() = runBlocking {
        val server = FakeServer { json("[]") }

        assertEquals(MemoryResult.Success(emptyList()), server.repository.load())
    }

    @Test
    fun load_refreshRefused_isSessionExpired() = runBlocking {
        val server = FakeServer { json("""{"status":401,"code":"unauthorized"}""", HttpStatusCode.Unauthorized) }

        assertEquals(MemoryResult.Failed(MemoryError.SessionExpired), server.repository.load())
    }

    @Test
    fun load_rateLimited_isTooManyRequests() = runBlocking {
        val server = FakeServer { json("{}", HttpStatusCode.TooManyRequests) }

        assertEquals(MemoryResult.Failed(MemoryError.TooManyRequests), server.repository.load())
    }

    // Local database

    @Test
    fun load_savesPins_cachedGivesTheSameMemories() = runBlocking {
        val server = FakeServer { json("[$santorini,$bare]") }

        val loaded = (server.repository.load() as MemoryResult.Success).memories

        assertEquals(loaded, server.repository.cached())
    }

    @Test
    fun load_offline_keepsTheSavedMemories() = runBlocking {
        var offline = false
        val server = FakeServer { if (offline) throw IOException("offline") else json("[$santorini]") }
        server.repository.load()
        offline = true

        assertEquals(MemoryResult.Failed(MemoryError.Network), server.repository.load())
        assertEquals(listOf("7"), server.repository.cached().map { it.id })
    }

    @Test
    fun cached_nothingSaved_isEmpty() = runBlocking {
        assertEquals(emptyList<Memory>(), FakeServer { json("[]") }.repository.cached())
    }
}
