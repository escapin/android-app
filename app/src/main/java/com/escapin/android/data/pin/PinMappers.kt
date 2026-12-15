package com.escapin.android.data.pin

import android.text.format.DateUtils
import com.escapin.android.data.map.MapPin
import com.escapin.android.data.map.PinType
import com.escapin.android.data.memory.PinDto
import com.escapin.android.data.network.ApiError
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Mapping helpers between pin DTOs, map pins and errors */

/** Username first since it is unique, then first name if only one friend has it */
internal fun List<FriendDto>.findByName(typed: String): FriendDto? {
    val wanted = typed.removePrefix("@").trim()
    return firstOrNull { it.username.equals(wanted, ignoreCase = true) }
        ?: singleOrNull { it.name.equals(wanted, ignoreCase = true) }
}

internal fun PinVisibility.toApi(): String = when (this) {
    PinVisibility.Friends -> "friends"
    PinVisibility.Private -> "private"
    PinVisibility.Public -> "public"
}

internal fun PinDto.toMapPin(type: PinType) = MapPin(
    id = id.toString(),
    title = title,
    place = place.orEmpty(),
    latitude = latitude,
    longitude = longitude,
    type = type,
    photoCount = photos.size,
    timeAgo = timeAgo(createdAt),
    authorName = owner.name?.takeIf { it.isNotBlank() } ?: owner.username,
    liked = favorite,
    thumbnailUrl = photos.firstOrNull()?.let { it.thumbnailUrl ?: it.url },
)

/** "2026-12-13T10:15:30.123Z" -> "2 hours ago", in the language of the phone */
private fun timeAgo(createdAt: String): String {
    val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    val millis = runCatching {
        format.parse(createdAt.take(19))?.time
    }.getOrNull() ?: return ""
    return DateUtils.getRelativeTimeSpanString(millis, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
        .toString()
}

internal fun ApiError.toPinError(): PinError = when (this) {
    ApiError.Network -> PinError.Network
    ApiError.Unknown -> PinError.Unknown
    is ApiError.Http -> when {
        status == 401 -> PinError.SessionExpired
        status == 429 -> PinError.RateLimited
        status >= 500 -> PinError.Server
        status == 413 || status == 415 -> PinError.Photo
        code == "validation_failed" -> when (fields.firstOrNull()?.field) {
            "mediaIds", "file" -> PinError.Photo
            "pinDate" -> PinError.FutureDate
            else -> PinError.Rejected
        }

        else -> PinError.Unknown
    }
}
