package com.escapin.android.data.pin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Request and response bodies of the pin routes */

/** User as returned by the pin and friend routes */
@Serializable
data class FriendDto(
    val id: Long,
    @SerialName("pseudo") val username: String,
    val name: String? = null,
    val avatarMediaId: String? = null,
)

/** Response POST /media (also used in [PinDto.photos]) */
@Serializable
data class MediaDto(
    val id: String,
    val url: String,
    val thumbnailUrl: String? = null,
)

/** POST /pins */
@Serializable
data class CreatePinBody(
    val title: String,
    val latitude: Double,
    val longitude: Double,
    val place: String? = null,
    val countryCode: String? = null,
    val pinDate: String? = null,
    val description: String? = null,
    val participantIds: List<Long> = emptyList(),
    val mediaIds: List<String> = emptyList(),
    val visibility: String,
)

/** Response of POST /pins, GET /me/pins and GET /me/friends/pins */
@Serializable
data class PinDto(
    val id: Long,
    val owner: FriendDto,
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
    val participants: List<FriendDto> = emptyList(),
    val photos: List<MediaDto> = emptyList(),
)
