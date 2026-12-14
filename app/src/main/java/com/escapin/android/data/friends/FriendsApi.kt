package com.escapin.android.data.friends

import com.escapin.android.data.memory.PinDto
import com.escapin.android.data.network.ApiResult
import com.escapin.android.data.network.apiCall
import com.escapin.android.data.profile.MediaDto
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.http.encodeURLPathPart

/** Backend calls for the friends page, the token is added by ApiClient */

class FriendsApi(private val client: HttpClient) {

    /** 200 + my friends */
    suspend fun myFriends(): ApiResult<List<UserSummaryDto>> = apiCall {
        client.get("me/friends")
    }

    /** 200 + pending received requests */
    suspend fun requestsReceived(): ApiResult<List<UserSummaryDto>> = apiCall {
        client.get("me/friend-requests")
    }

    /** 201 SENT or 200 ACCEPTED, 409 already_friends or request_already_sent, 422 for my own id */
    suspend fun sendRequest(id: Long): ApiResult<SendRequestDto> = apiCall {
        client.post("friend-requests/$id")
    }

    /** 204, 404 request_not_found when the request is gone */
    suspend fun acceptRequest(id: Long): ApiResult<Unit> = apiCall {
        client.post("me/friend-requests/$id/accept")
    }

    /** 204, the other user is not told, 404 request_not_found */
    suspend fun declineRequest(id: Long): ApiResult<Unit> = apiCall {
        client.post("me/friend-requests/$id")
    }

    /** 204, 404 friend_not_found, the backend uses POST and not DELETE here */
    suspend fun removeFriend(id: Long): ApiResult<Unit> = apiCall {
        client.post("me/friends/$id")
    }

    /** 200 + up to 20 users whose username contains [query], empty under 2 chars, 422 when blank */
    suspend fun runSearch(query: String): ApiResult<List<UserSummaryDto>> = apiCall {
        client.get("users/search") {
            parameter("query", query)
        }
    }

    /** 200 + [PublicProfileDto], 404 when nobody has this username */
    suspend fun publicProfile(username: String): ApiResult<PublicProfileDto> = apiCall {
        client.get("users/${username.encodeURLPathPart()}")
    }

    /** 200 + [MediaDto] with the URL of an avatar id */
    suspend fun media(id: String): ApiResult<MediaDto> = apiCall {
        client.get("media/$id")
    }

    /** 200 + non private pins of my friends, used for their last activity */
    suspend fun friendsPins(): ApiResult<List<PinDto>> = apiCall {
        client.get("me/friends/pins")
    }
}
