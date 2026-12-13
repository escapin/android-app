package com.escapin.android.data.pin

import com.escapin.android.data.network.ApiResult
import com.escapin.android.data.network.apiCall
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.delete
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders

private const val UPLOAD_TIMEOUT_MS = 60_000L

/**
 * Calls API requests for pins (all of them need an access token)
 */
class PinApi(private val client: HttpClient) {
    /** 200 + list of [PinDto] */
    suspend fun myPins(token: String): ApiResult<List<PinDto>> {
        return apiCall {
            client.get("me/pins") {
                bearerAuth(token)
            }
        }
    }

    /** 200 + list of [PinDto] */
    suspend fun friendsPins(token: String): ApiResult<List<PinDto>> {
        return apiCall {
            client.get("me/friends/pins") {
                bearerAuth(token)
            }
        }
    }

    /** 201 + [PinDto] */
    suspend fun createPin(token: String, body: CreatePinBody): ApiResult<PinDto> {
        return apiCall {
            client.post("pins") {
                bearerAuth(token)
                setBody(body)
            }
        }
    }

    /** 200 + list of [FriendDto] */
    suspend fun friends(token: String): ApiResult<List<FriendDto>> {
        return apiCall {
            client.get("me/friends") {
                bearerAuth(token)
            }
        }
    }

    /** 201 + [MediaDto] */
    suspend fun uploadPinPhoto(token: String, jpeg: ByteArray): ApiResult<MediaDto> {
        return apiCall {
            client.post("media") {
                bearerAuth(token)
                timeout {
                    requestTimeoutMillis = UPLOAD_TIMEOUT_MS
                    socketTimeoutMillis = UPLOAD_TIMEOUT_MS
                }
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            append("kind", "pin_photo")
                            append(
                                "file",
                                jpeg,
                                Headers.build {
                                    append(HttpHeaders.ContentType, "image/jpeg")
                                    append(HttpHeaders.ContentDisposition, "filename=\"photo.jpg\"")
                                },
                            )
                        },
                    ),
                )
            }
        }
    }

    /** 204 */
    suspend fun deleteMedia(token: String, id: String): ApiResult<Unit> {
        return apiCall {
            client.delete("media/$id") {
                bearerAuth(token)
            }
        }
    }
}
