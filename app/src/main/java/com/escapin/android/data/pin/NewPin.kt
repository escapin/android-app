package com.escapin.android.data.pin

/** Pin draft from the map and the new pin filled in the form */

const val MAX_PIN_PHOTOS = 10

enum class PinVisibility { Friends, Private, Public }

data class NewPin(
    val title: String,
    val description: String?,
    val latitude: Double,
    val longitude: Double,
    val visibility: PinVisibility,
    val photoUris: List<String>,
    val date: String, // yyyy-MM-dd
    val withWho: List<String> = emptyList(),
)

data class PinDraft(
    val latitude: Double,
    val longitude: Double,
    val photoUris: List<String> = emptyList(),
    val located: Boolean = false,
    val date: String? = null, // Date the photo was taken
) : java.io.Serializable
