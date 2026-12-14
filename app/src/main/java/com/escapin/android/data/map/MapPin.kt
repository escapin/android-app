package com.escapin.android.data.map

/** Pin as shown on the map */

enum class PinType {
    Mine,
    Friends,
    Custom
}

data class MapPin(
    val id: String,
    val title: String,
    val place: String,
    val latitude: Double,
    val longitude: Double,
    val type: PinType,
    val photoCount: Int,
    val timeAgo: String,
    val authorName: String,
    val liked: Boolean = false,
    val thumbnailUrl: String? = null,
)
