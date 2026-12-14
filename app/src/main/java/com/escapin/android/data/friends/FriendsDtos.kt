package com.escapin.android.data.friends

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Request and response bodies of the friend routes */

/** User from the friends, requests and search routes, avatarMediaId is a media id and not a URL */
@Serializable
data class UserSummaryDto(
    val id: Long,
    @SerialName("pseudo") val username: String,
    val name: String? = null,
    val avatarMediaId: String? = null,
)

/** Outcome of a friend request: SENT, or ACCEPTED when the other user had already asked */
@Serializable
data class SendRequestDto(val outcome: String)

/** Public profile, avatarMediaId and bannerMediaId hold image URLs valid for 1 hour despite their names */
@Serializable
data class PublicProfileDto(
    val name: String? = null,
    @SerialName("pseudo") val username: String? = null,
    val surname: String? = null,
    val avatarMediaId: String? = null,
    val bannerMediaId: String? = null,
)
