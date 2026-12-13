package com.escapin.android.data.amis

import kotlinx.serialization.Serializable

/**
 * Un utilisateur tel que le back le renvoie dans `GET /me/friends`, `GET /me/friend-requests`
 * et `GET /users/search`.
 *
 * @param name prénom, `null` s'il n'est pas rempli.
 * @param avatarMediaId id du média (UUID), pas une URL : l'URL se demande à `GET /media/{id}`.
 */
@Serializable
data class UtilisateurDto(
    val id: Long,
    val pseudo: String,
    val name: String? = null,
    val avatarMediaId: String? = null,
)

/**
 * Réponse de `POST /friend-requests/{id}` :
 * - `SENT` (201) : la demande est partie ;
 * - `ACCEPTED` (200) : l'autre m'avait déjà envoyé une demande, nous sommes donc amis.
 */
@Serializable
data class EnvoiDemandeDto(val outcome: String)

/**
 * Réponse de `GET /users/{pseudo}` (profil public). Comme pour `GET /users/me`, [avatarMediaId]
 * et [bannerMediaId] contiennent l'URL de l'image (valable 1 h), malgré leur nom.
 */
@Serializable
data class ProfilPublicDto(
    val name: String? = null,
    val pseudo: String? = null,
    val surname: String? = null,
    val avatarMediaId: String? = null,
    val bannerMediaId: String? = null,
)
