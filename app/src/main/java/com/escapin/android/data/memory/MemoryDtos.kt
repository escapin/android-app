package com.escapin.android.data.memory

import com.escapin.android.data.profile.MediaDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Request and response bodies of the pin routes used by the memory pages */

/** Pin as returned by the backend, shown as a memory in the app, pinDate is yyyy-MM-dd */
@Serializable
data class PinDto(
    val id: Long,
    val owner: PersonDto,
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
    val participants: List<PersonDto> = emptyList(),
    val photos: List<MediaDto> = emptyList(),
)

/** Owner of a pin or a person who was there, always a friend */
@Serializable
data class PersonDto(
    val id: Long,
    @SerialName("pseudo") val username: String,
    val name: String? = null,
    val avatarMediaId: String? = null,
)

/** Body of POST /pins, mediaIds are uploaded photos in display order, null pinDate means today */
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
    val visibility: String = "friends",
)
