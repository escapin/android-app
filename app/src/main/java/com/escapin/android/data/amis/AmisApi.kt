package com.escapin.android.data.amis

import com.escapin.android.data.network.ApiResult
import com.escapin.android.data.network.apiCall
import com.escapin.android.data.profil.MediaDto
import com.escapin.android.data.souvenir.PinDto
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.http.encodeURLPathPart

/**
 * Appels du back pour la page Amis et le profil d'un ami. Le token est ajouté par le client HTTP
 * ([com.escapin.android.data.network.ApiClient]) : rien à faire ici.
 *
 * Limites du back : 60 appels / min pour la liste, les demandes et les actions (accepter, refuser,
 * retirer) ; 30 recherches / min ; 20 demandes envoyées / heure ; 5 profils publics / 5 min.
 */
class AmisApi(private val client: HttpClient) {

    /** 200 + mes amis. */
    suspend fun mesAmis(): ApiResult<List<UtilisateurDto>> = apiCall {
        client.get("me/friends")
    }

    /** 200 + les demandes reçues, en attente. */
    suspend fun demandesRecues(): ApiResult<List<UtilisateurDto>> = apiCall {
        client.get("me/friend-requests")
    }

    /**
     * 201 `SENT` ou 200 `ACCEPTED` (voir [EnvoiDemandeDto]) ;
     * 409 `already_friends` / `request_already_sent` ; 422 si [id] est mon propre id.
     */
    suspend fun envoyerDemande(id: Long): ApiResult<EnvoiDemandeDto> = apiCall {
        client.post("friend-requests/$id")
    }

    /** 204 ; 404 `request_not_found` si la demande n'existe plus. */
    suspend fun accepterDemande(id: Long): ApiResult<Unit> = apiCall {
        client.post("me/friend-requests/$id/accept")
    }

    /** 204 (le refus n'est pas notifié à l'autre) ; 404 `request_not_found`. */
    suspend fun refuserDemande(id: Long): ApiResult<Unit> = apiCall {
        client.post("me/friend-requests/$id")
    }

    /** 204 ; 404 `friend_not_found`. Le back utilise POST (et pas DELETE) pour cette route. */
    suspend fun retirerAmi(id: Long): ApiResult<Unit> = apiCall {
        client.post("me/friends/$id")
    }

    /**
     * 200 + 20 utilisateurs max dont le pseudo contient [requete] (sans moi). Le back renvoie une
     * liste vide sous 2 caractères et 422 si [requete] est vide.
     */
    suspend fun rechercher(requete: String): ApiResult<List<UtilisateurDto>> = apiCall {
        client.get("users/search") {
            parameter("query", requete)
        }
    }

    /** 200 + [ProfilPublicDto] ; 404 si personne n'a ce pseudo. */
    suspend fun profilPublic(pseudo: String): ApiResult<ProfilPublicDto> = apiCall {
        client.get("users/${pseudo.encodeURLPathPart()}")
    }

    /** 200 + [MediaDto] : URL d'un avatar à partir de son id. */
    suspend fun media(id: String): ApiResult<MediaDto> = apiCall {
        client.get("media/$id")
    }

    /** 200 + les pins de mes amis (sauf les privés) : sert à afficher leur dernière activité. */
    suspend fun pinsDesAmis(): ApiResult<List<PinDto>> = apiCall {
        client.get("me/friends/pins")
    }
}
