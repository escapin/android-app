package com.escapin.android.data.souvenir

import com.escapin.android.data.model.Souvenir
import com.escapin.android.data.network.ApiError
import com.escapin.android.data.network.ApiResult

/** Résultat du chargement d'un souvenir. */
sealed interface SouvenirResultat {
    data class Succes(val souvenir: Souvenir) : SouvenirResultat

    /** L'utilisateur n'a encore aucun souvenir (seulement quand on demande « le plus récent »). */
    data object Aucun : SouvenirResultat

    data class Echec(val erreur: SouvenirErreur) : SouvenirResultat
}

/** Ce qui peut échouer sur les pages Souvenir. Chaque cas a son message dans strings.xml. */
enum class SouvenirErreur {
    Reseau,
    Serveur,
    TropDeRequetes,
    SessionExpiree,
    /** Le souvenir demandé n'est pas (ou plus) dans mes pins. */
    Introuvable,
    Inconnue,
}

/**
 * Relie les pages Souvenir au back.
 *
 * Le back n'a pas de route pour lire un seul pin : [charger] demande la liste `GET /me/pins`
 * et y cherche le souvenir voulu. Les URL des photos ne sont valables qu'une heure : la page
 * recharge donc le souvenir à chaque ouverture.
 */
class SouvenirRepository(private val api: SouvenirApi) {

    /** Mes souvenirs, du plus récent au plus ancien. */
    suspend fun mesSouvenirs(): ApiResult<List<Souvenir>> = when (val reponse = api.mesPins()) {
        is ApiResult.Success -> ApiResult.Success(reponse.value.map { it.versSouvenir() })
        is ApiResult.Failure -> reponse
    }

    /**
     * Le souvenir [id] (un de mes pins), ou le plus récent si [id] vaut `null`
     * (pratique pour tester la page tant que la liste des souvenirs n'existe pas).
     */
    suspend fun charger(id: String?): SouvenirResultat {
        val souvenirs = when (val reponse = mesSouvenirs()) {
            is ApiResult.Failure -> return SouvenirResultat.Echec(reponse.error.versSouvenirErreur())
            is ApiResult.Success -> reponse.value
        }
        if (id == null) {
            return souvenirs.firstOrNull()?.let { SouvenirResultat.Succes(it) } ?: SouvenirResultat.Aucun
        }
        return souvenirs.firstOrNull { it.id == id }?.let { SouvenirResultat.Succes(it) }
            ?: SouvenirResultat.Echec(SouvenirErreur.Introuvable)
    }
}

/**
 * Pin du back → [Souvenir] affiché par l'app.
 * - la 1re photo sert de couverture, les suivantes forment la galerie ;
 * - « Avec qui » montre le prénom de l'ami, ou son pseudo s'il n'a pas mis de prénom ;
 * - un lieu ou une description absents deviennent `""` (l'écran ne les affiche pas).
 */
internal fun PinDto.versSouvenir(): Souvenir = Souvenir(
    id = id.toString(),
    titre = title,
    lieu = place.orEmpty(),
    date = pinDate,
    avecQui = participants.map { it.nomAffiche() },
    description = description.orEmpty(),
    couverture = photos.firstOrNull()?.url.orEmpty(),
    photos = photos.drop(1).map { it.url },
    favori = favorite,
)

internal fun PersonneDto.nomAffiche(): String = name?.trim()?.takeIf { it.isNotEmpty() } ?: pseudo

internal fun ApiError.versSouvenirErreur(): SouvenirErreur = when (this) {
    ApiError.Network -> SouvenirErreur.Reseau
    ApiError.Unknown -> SouvenirErreur.Inconnue
    is ApiError.Http -> when {
        status == 401 -> SouvenirErreur.SessionExpiree
        status == 404 -> SouvenirErreur.Introuvable
        status == 429 -> SouvenirErreur.TropDeRequetes
        status >= 500 -> SouvenirErreur.Serveur
        else -> SouvenirErreur.Inconnue
    }
}
