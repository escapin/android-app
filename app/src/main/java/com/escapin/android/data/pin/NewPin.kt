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
    val date: String, // yyyy-MM-dd
    val withWho: List<String> = emptyList(),
)

/** Ce que le tiroir + transmet à l'écran de finalisation. [located] : la position vient d'une photo ou du GPS. */
data class PinDraft(
    val latitude: Double,
    val longitude: Double,
    val photoUris: List<String> = emptyList(),
    val located: Boolean = false,
    val date: String? = null, // date de prise de vue de la photo
) : java.io.Serializable
