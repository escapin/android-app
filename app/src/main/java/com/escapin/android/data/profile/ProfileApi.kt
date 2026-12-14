package com.escapin.android.data.profile

import com.escapin.android.data.auth.UsernameAvailabilityDto
import com.escapin.android.data.memory.PinDto
import com.escapin.android.data.network.ApiResult
import com.escapin.android.data.network.apiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders

/** Backend calls for the profile page, the token is added by ApiClient */

class ProfileApi(private val client: HttpClient) {

    /** 200 + [ProfileDto], 10 calls per min */
    suspend fun myProfile(): ApiResult<ProfileDto> = apiCall {
        client.get("users/me")
    }

    /** 200 + updated [ProfileDto], 5 calls per min */
    suspend fun modifier(body: UpdateProfileBody): ApiResult<ProfileDto> = apiCall {
        client.patch("users/me/change-data") {
            setBody(body)
        }
    }

    /** 201 + [MediaDto], kind is avatar or banner, the media is deleted if not linked within 24 hours */
    suspend fun uploadImage(kind: String, image: ImageToUpload): ApiResult<MediaDto> = apiCall {
        client.post("media") {
            setBody(
                MultiPartFormDataContent(
                    formData {
                        append("kind", kind)
                        append(
                            "file",
                            image.bytes,
                            Headers.build {
                                append(HttpHeaders.ContentType, image.mimeType)
                                // Without a filename the backend does not see the part as a file
                                append(HttpHeaders.ContentDisposition, "filename=\"${image.fileName}\"")
                            },
                        )
                    },
                ),
            )
        }
    }

    /** 200 + [MediaDto] with a fresh URL for a media id */
    suspend fun media(id: String): ApiResult<MediaDto> = apiCall {
        client.get("media/$id")
    }

    /** 200 + my pins, used for the pin and country counts */
    suspend fun myPins(): ApiResult<List<PinDto>> = apiCall {
        client.get("me/pins")
    }

    /** 200 + friends list, only the count is used */
    suspend fun myFriends(): ApiResult<List<FriendDto>> = apiCall {
        client.get("me/friends")
    }

    /** 200 + username availability, 422 when the username is reserved or invalid */
    suspend fun usernameAvailable(username: String): ApiResult<UsernameAvailabilityDto> = apiCall {
        client.get("pseudo-availability") {
            parameter("pseudo", username)
        }
    }
}
