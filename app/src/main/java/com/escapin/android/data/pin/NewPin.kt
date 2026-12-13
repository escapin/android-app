package com.escapin.android.data.pin

const val MAX_PIN_PHOTOS = 10

enum class PinVisibility { Friends, Private, Public }

data class NewPin(
    val title: String,
    val description: String?,
    val latitude: Double,
    val longitude: Double,
    val visibility: PinVisibility,
    val photoUris: List<String>,
)
