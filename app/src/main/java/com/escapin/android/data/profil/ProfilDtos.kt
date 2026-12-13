package com.escapin.android.data.profil

import kotlinx.serialization.Serializable

/**
 * Réponse de `GET /users/me` et de `PATCH /users/me/change-data`.
 *
 * Correspondance avec le front : [name] = prénom, [surname] = nom, [homeCity] = ville.
 * Malgré leur nom, [avatarMediaId] et [bannerMediaId] contiennent l'URL de l'image (valable 1 h)
 * une fois le correctif back appliqué. [ProfilRepository] accepte aussi un simple id.
 */
@Serializable
data class ProfilDto(
    val id: Long,
    val email: String? = null,
    val name: String? = null,
    val pseudo: String? = null,
    val surname: String? = null,
    val homeCity: String? = null,
    val avatarMediaId: String? = null,
    val bannerMediaId: String? = null,
)

/**
 * Body de `PATCH /users/me/change-data`. Un champ `null` n'est pas envoyé et le back le laisse tel
 * quel : on n'envoie que ce qui a changé. Pour vider un champ (ex. la ville), on envoie `""`.
 */
@Serializable
data class ModificationProfilBody(
    val pseudo: String? = null,
    val name: String? = null,
    val surname: String? = null,
    val email: String? = null,
    val homeCity: String? = null,
    val avatarMediaId: String? = null,
    val bannerMediaId: String? = null,
) {
    val estVide: Boolean get() = this == ModificationProfilBody()
}

/** Réponse de `POST /media` et `GET /media/{id}`. [url] est valable 1 h. */
@Serializable
data class MediaDto(
    val id: String,
    val kind: String,
    val url: String,
    val thumbnailUrl: String? = null,
)

/** Un élément de `GET /me/friends` : seul le nombre d'amis sert à la page Profil. */
@Serializable
data class AmiDto(
    val id: Long,
    val pseudo: String,
)
