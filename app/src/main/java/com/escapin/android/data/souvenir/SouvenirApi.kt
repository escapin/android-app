package com.escapin.android.data.souvenir

import com.escapin.android.data.network.ApiResult
import com.escapin.android.data.network.apiCall
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody

/**
 * Appels du back pour les souvenirs (les « pins » côté back). Le token est ajouté par le client
 * HTTP ([com.escapin.android.data.network.ApiClient]) : rien à faire ici.
 */
class SouvenirApi(private val client: HttpClient) {

    /** 200 + mes pins, du plus récent au plus ancien (date du souvenir, puis date de création). */
    suspend fun mesPins(): ApiResult<List<PinDto>> = apiCall {
        client.get("me/pins")
    }

    /** 200 + les pins de mes amis, sauf ceux qu'ils ont mis en privé. */
    suspend fun pinsDesAmis(): ApiResult<List<PinDto>> = apiCall {
        client.get("me/friends/pins")
    }

    /** 201 + le [PinDto] créé ; 422 si un champ est refusé (titre vide, date future…). */
    suspend fun creer(body: CreationPinBody): ApiResult<PinDto> = apiCall {
        client.post("pins") {
            setBody(body)
        }
    }
}
