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

/** Response POST /media */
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

// Pins themselves use memory.PinDto, shared with the memories, the profile and the local database
