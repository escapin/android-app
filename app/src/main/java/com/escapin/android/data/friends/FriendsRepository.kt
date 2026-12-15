package com.escapin.android.data.friends

import com.escapin.android.data.local.FriendDao
import com.escapin.android.data.local.save
import com.escapin.android.data.local.toFriend
import com.escapin.android.data.local.toRequest
import com.escapin.android.data.memory.PinDto
import com.escapin.android.data.model.Friend
import com.escapin.android.data.model.FriendActivity
import com.escapin.android.data.model.FriendRequest
import com.escapin.android.data.model.PublicProfile
import com.escapin.android.data.model.UserFound
import com.escapin.android.data.network.ApiError
import com.escapin.android.data.network.ApiResult
import com.escapin.android.ui.screens.friends.normalizeUsername
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** Friends data: list, requests, search and public profiles */

/** Errors of the friends pages, each one has a message in strings.xml */
enum class FriendsError {
    Network,
    Server,
    TooManyRequests,
    SessionExpired,
    /** The request, friend or profile no longer exists (404) */
    NotFound,
    Unknown,
}

sealed interface FriendsResult {
    data class Success(val friends: List<Friend>, val requests: List<FriendRequest>) : FriendsResult
    data class Failed(val error: FriendsError) : FriendsResult
}

sealed interface SearchResult {
    data class Success(val users: List<UserFound>) : SearchResult
    data class Failed(val error: FriendsError) : SearchResult
}

sealed interface SendRequestResult {
    data object Sent : SendRequestResult

    /** The other user had already asked, so the backend made us friends */
    data object BecameFriends : SendRequestResult

    data object AlreadySent : SendRequestResult
    data object AlreadyFriends : SendRequestResult

    /** Nobody has this exact username */
    data object UnknownUsername : SendRequestResult

    data class Failed(val error: FriendsError) : SendRequestResult
}

sealed interface PublicProfileResult {
    data class Success(val profile: PublicProfile) : PublicProfileResult
    data class Failed(val error: FriendsError) : PublicProfileResult
}

/** Friends data from the backend, with avatar URLs and public profiles cached in memory, lists in the local database */
class FriendsRepository(
    private val api: FriendsApi,
    private val cache: FriendDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private class Cached<T>(val value: T, val storedAt: Long)

    /** Media id to URL, backend URLs last 1 hour so they are kept 45 min */
    private val avatars = ConcurrentHashMap<String, Cached<String>>()

    /** Lowercase username to public profile */
    private val profiles = ConcurrentHashMap<String, Cached<PublicProfile>>()

    /** Friends of the last load, to show the start of their profile right away */
    @Volatile
    private var recentFriends: List<Friend> = emptyList()

    suspend fun load(): FriendsResult = coroutineScope {
        val friendsAsync = async { api.myFriends() }
        val requestsAsync = async { api.requestsReceived() }
        val pinsAsync = async { api.friendsPins() }

        val friendsDto = when (val r = friendsAsync.await()) {
            is ApiResult.Failure -> return@coroutineScope FriendsResult.Failed(r.error.toFriendsError())
            is ApiResult.Success -> r.value
        }
        val requestsDto = when (val r = requestsAsync.await()) {
            is ApiResult.Failure -> return@coroutineScope FriendsResult.Failed(r.error.toFriendsError())
            is ApiResult.Success -> r.value
        }
        val activities = (pinsAsync.await() as? ApiResult.Success)?.value?.let(::recentActivities).orEmpty()

        val urls = avatarUrls((friendsDto + requestsDto).mapNotNull { it.avatarMediaId })
        val friends = friendsDto.map { dto ->
            Friend(
                id = dto.id.toString(),
                name = dto.displayName(),
                username = dto.username,
                avatar = dto.avatarMediaId?.let { urls[it] },
                activity = activities[dto.id],
            )
        }
        val requests = requestsDto.map { dto ->
            FriendRequest(
                id = dto.id.toString(),
                name = dto.displayName(),
                username = dto.username,
                avatar = dto.avatarMediaId?.let { urls[it] },
            )
        }
        recentFriends = friends
        cache.save(friends, requests)
        FriendsResult.Success(friends = friends, requests = requests)
    }

    /** Lists of the last successful load, null if none was saved */
    suspend fun cachedLists(): FriendsResult.Success? {
        val friends = cache.friends().map { it.toFriend() }
        val requests = cache.requests().map { it.toRequest() }
        if (friends.isEmpty() && requests.isEmpty()) return null
        recentFriends = friends
        return FriendsResult.Success(friends = friends, requests = requests)
    }

    /** Keeps the lists changed by an accept, decline or remove, so offline shows them as they are now */
    suspend fun saveLists(friends: List<Friend>, requests: List<FriendRequest>) {
        recentFriends = friends
        cache.save(friends, requests)
    }

    /** [query] must already be checked by [searchQuery] */
    suspend fun runSearch(query: String): SearchResult = when (val r = api.runSearch(query)) {
        is ApiResult.Failure -> SearchResult.Failed(r.error.toFriendsError())
        is ApiResult.Success -> {
            val urls = avatarUrls(r.value.mapNotNull { it.avatarMediaId })
            SearchResult.Success(
                r.value.map { dto ->
                    UserFound(
                        id = dto.id.toString(),
                        name = dto.displayName(),
                        username = dto.username,
                        avatar = dto.avatarMediaId?.let { urls[it] },
                    )
                },
            )
        }
    }

    suspend fun sendRequest(id: String): SendRequestResult {
        val idBack = id.toLongOrNull() ?: return SendRequestResult.Failed(FriendsError.NotFound)
        return when (val r = api.sendRequest(idBack)) {
            is ApiResult.Success ->
                if (r.value.outcome == "ACCEPTED") SendRequestResult.BecameFriends else SendRequestResult.Sent
            is ApiResult.Failure -> {
                val error = r.error
                when {
                    error is ApiError.Http && error.code == "already_friends" -> SendRequestResult.AlreadyFriends
                    error is ApiError.Http && error.code == "request_already_sent" -> SendRequestResult.AlreadySent
                    else -> SendRequestResult.Failed(error.toFriendsError())
                }
            }
        }
    }

    /** Finds the user with exactly this username, sends the request and returns the user for the message */
    suspend fun addByUsername(username: String): Pair<UserFound?, SendRequestResult> {
        val query = (searchQuery(username) as? SearchQuery.Valid)?.text
            ?: return null to SendRequestResult.UnknownUsername
        val foundUsers = when (val r = runSearch(query)) {
            is SearchResult.Failed -> return null to SendRequestResult.Failed(r.error)
            is SearchResult.Success -> r.users
        }
        val target = foundUsers.firstOrNull { it.username.equals(query, ignoreCase = true) }
            ?: return null to SendRequestResult.UnknownUsername
        return target to sendRequest(target.id)
    }

    suspend fun accept(id: String): FriendsError? = action(id) { api.acceptRequest(it) }

    suspend fun decline(id: String): FriendsError? = action(id) { api.declineRequest(it) }

    suspend fun remove(id: String): FriendsError? = action(id) { api.removeFriend(it) }

    private suspend fun action(id: String, call: suspend (Long) -> ApiResult<Unit>): FriendsError? {
        val idBack = id.toLongOrNull() ?: return FriendsError.NotFound
        return when (val r = call(idBack)) {
            is ApiResult.Success -> null
            is ApiResult.Failure -> r.error.toFriendsError()
        }
    }

    /** Start of a friend profile taken from the last friends list, null when not found */
    fun cached(username: String): PublicProfile? {
        profiles[username.lowercase()]?.let { return it.value }
        val friend = recentFriends.firstOrNull { it.username.equals(username, ignoreCase = true) } ?: return null
        return PublicProfile(
            username = friend.username,
            firstName = if (friend.name != friend.username) friend.name else "",
            avatar = friend.avatar,
        )
    }

    suspend fun publicProfile(username: String): PublicProfileResult {
        val key = username.lowercase()
        profiles[key]?.takeIf { clock() - it.storedAt < PROFILE_TTL }?.let { return PublicProfileResult.Success(it.value) }

        return when (val r = api.publicProfile(username)) {
            is ApiResult.Failure -> PublicProfileResult.Failed(r.error.toFriendsError())
            is ApiResult.Success -> {
                val dto = r.value
                val profile = PublicProfile(
                    username = dto.username?.takeIf { it.isNotBlank() } ?: username,
                    firstName = dto.name?.trim().orEmpty(),
                    lastName = dto.surname?.trim().orEmpty(),
                    avatar = imageUrl(dto.avatarMediaId),
                    banner = imageUrl(dto.bannerMediaId),
                )
                profiles[key] = Cached(profile, clock())
                PublicProfileResult.Success(profile)
            }
        }
    }

    /** The backend puts the URL in avatarMediaId, an id means an old backend so the URL is fetched */
    private suspend fun imageUrl(value: String?): String? = when {
        value.isNullOrBlank() -> null
        value.startsWith("http://") || value.startsWith("https://") -> value
        else -> avatarUrls(listOf(value))[value]
    }

    /** URL of each media in parallel, thumbnail first, missing media are skipped */
    private suspend fun avatarUrls(ids: List<String>): Map<String, String> = coroutineScope {
        val now = clock()
        ids.distinct()
            .map { id ->
                async {
                    val cached = avatars[id]?.takeIf { now - it.storedAt < AVATAR_TTL }?.value
                    val url = cached ?: (api.media(id) as? ApiResult.Success)?.value
                        ?.let { it.thumbnailUrl ?: it.url }
                        ?.also { avatars[id] = Cached(it, now) }
                    url?.let { id to it }
                }
            }
            .awaitAll()
            .filterNotNull()
            .toMap()
    }

    private companion object {
        const val AVATAR_TTL = 45 * 60 * 1000L
        const val PROFILE_TTL = 30 * 60 * 1000L
    }
}

// Pure logic, tested in FriendsRepositoryTest

/** What the search bar can send to the backend */
sealed interface SearchQuery {
    data object Empty : SearchQuery

    /** One char only: the backend would return an empty list */
    data object TooShort : SearchQuery

    /** Char not allowed in a username, or more than 30 chars */
    data object Invalid : SearchQuery

    data class Valid(val text: String) : SearchQuery
}

/** Checks the search input with the backend username rules, without @, spaces and case */
fun searchQuery(input: String): SearchQuery {
    val text = normalizeUsername(input).lowercase()
    return when {
        text.isEmpty() -> SearchQuery.Empty
        text.length > USERNAME_MAX || !Regex("^[a-z0-9_.]+$").matches(text) -> SearchQuery.Invalid
        text.length < SEARCH_MIN -> SearchQuery.TooShort
        else -> SearchQuery.Valid(text)
    }
}

private const val USERNAME_MAX = 30
private const val SEARCH_MIN = 2

/** First name, or username when the person has no first name */
internal fun UserSummaryDto.displayName(): String = name?.trim()?.takeIf { it.isNotEmpty() } ?: username

/** Last activity of each friend by id: their latest created pin, unreadable dates are skipped */
internal fun recentActivities(pins: List<PinDto>): Map<Long, FriendActivity> =
    pins.mapNotNull { pin -> instantMillis(pin.createdAt)?.let { pin to it } }
        .groupBy { (pin, _) -> pin.owner.id }
        .mapValues { (_, friendPins) ->
            val (pin, time) = friendPins.maxBy { it.second }
            FriendActivity(
                text = pin.title,
                time = time,
                photo = pin.photos.firstOrNull()?.let { it.thumbnailUrl ?: it.url },
            )
        }

/** Backend Instant text to epoch millis, written by hand since java.time needs API 26, null if unreadable */
internal fun instantMillis(iso: String): Long? {
    val m = Regex("""^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})(?::(\d{2})(?:\.(\d+))?)?(Z|[+-]\d{2}:\d{2})$""")
        .matchEntire(iso.trim()) ?: return null
    val (year, month, day, hour, minute) = m.destructured
    val second = m.groupValues[6].ifEmpty { "0" }.toInt()
    val millis = m.groupValues[7].padEnd(3, '0').take(3).toInt()
    val zone = m.groupValues[8]

    val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(year.toInt(), month.toInt() - 1, day.toInt(), hour.toInt(), minute.toInt(), second)
        set(Calendar.MILLISECOND, millis)
    }
    val offset = if (zone == "Z") 0L else {
        val sign = if (zone.startsWith("-")) -1 else 1
        sign * (zone.substring(1, 3).toLong() * 60 + zone.substring(4, 6).toLong()) * 60_000
    }
    return calendar.timeInMillis - offset
}

internal fun ApiError.toFriendsError(): FriendsError = when (this) {
    ApiError.Network -> FriendsError.Network
    ApiError.Unknown -> FriendsError.Unknown
    is ApiError.Http -> when {
        status == 401 -> FriendsError.SessionExpired
        status == 404 -> FriendsError.NotFound
        status == 429 -> FriendsError.TooManyRequests
        status >= 500 -> FriendsError.Server
        else -> FriendsError.Unknown
    }
}
