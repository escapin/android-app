package com.escapin.android.data.souvenir

import com.escapin.android.data.profil.MediaDto
import kotlinx.serialization.Serializable

/**
 * Un pin tel que le back le renvoie (`GET /me/pins`, `GET /me/friends/pins`, `POST /pins`).
 * Dans l'app, un pin s'appelle un « souvenir » : [SouvenirRepository] le convertit en
 * [com.escapin.android.data.model.Souvenir].
 *
 * @param pinDate date ISO `yyyy-MM-dd`.
 * @param photos dans l'ordre d'affichage ; [MediaDto.url] est valable 1 h.
 */
@Serializable
data class PinDto(
    val id: Long,
    val owner: PersonneDto,
    val title: String,
    val description: String? = null,
    val place: String? = null,
    val countryCode: String? = null,
    val latitude: Double,
    val longitude: Double,
    val pinDate: String,
    val visibility: String,
    val favorite: Boolean = false,
    val createdAt: String,
    val participants: List<PersonneDto> = emptyList(),
    val photos: List<MediaDto> = emptyList(),
)

/** Le propriétaire d'un pin ou une personne présente (« Avec qui ») : toujours un ami. */
@Serializable
data class PersonneDto(
    val id: Long,
    val pseudo: String,
    val name: String? = null,
    val avatarMediaId: String? = null,
)

/**
 * Body de `POST /pins` (page « Nouveau pin »). [mediaIds] : photos `pin_photo` déjà envoyées
 * via `POST /media`, dans l'ordre d'affichage. [pinDate] `null` = aujourd'hui.
 */
@Serializable
data class CreationPinBody(
    val title: String,
    val latitude: Double,
    val longitude: Double,
    val place: String? = null,
    val countryCode: String? = null,
    val pinDate: String? = null,
    val description: String? = null,
    val participantIds: List<Long> = emptyList(),
    val mediaIds: List<String> = emptyList(),
    val visibility: String = "friends",
)
