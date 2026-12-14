package com.escapin.android.data.memory

import com.escapin.android.data.network.ApiResult
import com.escapin.android.data.network.apiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody

/** Backend calls for memories, called pins on the backend, the token is added by ApiClient */

class MemoryApi(private val client: HttpClient) {

    /** 200 + my pins, newest first */
    suspend fun myPins(): ApiResult<List<PinDto>> = apiCall {
        client.get("me/pins")
    }

    /** 200 + non private pins of my friends */
    suspend fun friendsPins(): ApiResult<List<PinDto>> = apiCall {
        client.get("me/friends/pins")
    }

    /** 201 + the created [PinDto], 422 when a field is refused */
    suspend fun create(body: CreatePinBody): ApiResult<PinDto> = apiCall {
        client.post("pins") {
            setBody(body)
        }
    }
}
