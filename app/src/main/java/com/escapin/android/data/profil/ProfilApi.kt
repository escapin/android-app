package com.escapin.android.data.profil

import com.escapin.android.data.auth.PseudoAvailabilityDto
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

/**
 * Appels du back pour la page Profil. Le token est ajouté par le client HTTP
 * ([com.escapin.android.data.network.ApiClient]) : rien à faire ici.
 */
class ProfilApi(private val client: HttpClient) {

    /** 200 + [ProfilDto] (10 appels / min) */
    suspend fun monProfil(): ApiResult<ProfilDto> = apiCall {
        client.get("users/me")
    }

    /** 200 + [ProfilDto] à jour (5 appels / min) */
    suspend fun modifier(body: ModificationProfilBody): ApiResult<ProfilDto> = apiCall {
        client.patch("users/me/change-data") {
            setBody(body)
        }
    }

    /**
     * 201 + [MediaDto]. `multipart/form-data` avec `kind` (`avatar` ou `banner`) et `file`
     * (JPEG ou PNG, 10 Mo max). Le back ne garde le média que s'il est relié au profil
     * dans les 24 h (sinon un job le supprime).
     */
    suspend fun envoyerImage(kind: String, image: ImageAEnvoyer): ApiResult<MediaDto> = apiCall {
        client.post("media") {
            setBody(
                MultiPartFormDataContent(
                    formData {
                        append("kind", kind)
                        append(
                            "file",
                            image.octets,
                            Headers.build {
                                append(HttpHeaders.ContentType, image.typeMime)
                                // Sans « filename », le back ne voit pas la partie comme un fichier.
                                append(HttpHeaders.ContentDisposition, "filename=\"${image.nomFichier}\"")
                            },
                        )
                    },
                ),
            )
        }
    }

    /** 200 + [MediaDto] : URL fraîche d'un média à partir de son id. */
    suspend fun media(id: String): ApiResult<MediaDto> = apiCall {
        client.get("media/$id")
    }

    /** 200 + liste d'amis (seul leur nombre est utilisé). */
    suspend fun mesAmis(): ApiResult<List<AmiDto>> = apiCall {
        client.get("me/friends")
    }

    /** 200 + `{pseudo, available}` ; 422 si le pseudo est réservé ou mal formé. */
    suspend fun pseudoDisponible(pseudo: String): ApiResult<PseudoAvailabilityDto> = apiCall {
        client.get("pseudo-availability") {
            parameter("pseudo", pseudo)
        }
    }
}
