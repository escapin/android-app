package com.escapin.android.data.profile

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Request and response bodies of the profile routes */

/** Own profile from the backend: name = first name, surname = last name, media fields hold URLs */
@Serializable
data class ProfileDto(
    val id: Long,
    val email: String? = null,
    val name: String? = null,
    @SerialName("pseudo") val username: String? = null,
    val surname: String? = null,
    val homeCity: String? = null,
    val avatarMediaId: String? = null,
    val bannerMediaId: String? = null,
)

/** PATCH body, null fields are not sent and an empty string clears a field */
@Serializable
data class UpdateProfileBody(
    @SerialName("pseudo") val username: String? = null,
    val name: String? = null,
    val surname: String? = null,
    val email: String? = null,
    val homeCity: String? = null,
    val avatarMediaId: String? = null,
    val bannerMediaId: String? = null,
) {
    val isEmpty: Boolean get() = this == UpdateProfileBody()
}

/** Media from POST /media and GET /media/{id}, url is valid for 1 hour */
@Serializable
data class MediaDto(
    val id: String,
    val kind: String,
    val url: String,
    val thumbnailUrl: String? = null,
)

/** Item of GET /me/friends, only the count is used */
@Serializable
data class FriendDto(
    val id: Long,
    @SerialName("pseudo") val username: String,
)
