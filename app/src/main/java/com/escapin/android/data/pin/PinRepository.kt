package com.escapin.android.data.pin

import android.text.format.DateUtils
import com.escapin.android.data.auth.SessionManager
import com.escapin.android.data.map.MapPin
import com.escapin.android.data.map.PinType
import com.escapin.android.data.network.ApiError
import com.escapin.android.data.network.ApiResult
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

sealed interface LoadPinsOutcome {
    data class Success(val pins: List<MapPin>) : LoadPinsOutcome
    data class Failure(val error: PinError) : LoadPinsOutcome
}

sealed interface CreatePinOutcome {
    data class Success(val pin: MapPin) : CreatePinOutcome
    data class Failure(val error: PinError) : CreatePinOutcome
}

class PinRepository(
    private val api: PinApi,
    private val session: SessionManager,
    private val photos: PhotoPreparer,
    private val places: PlaceResolver,
) {
    /** GET /me/pins + GET /me/friends/pins */
    suspend fun loadPins(): LoadPinsOutcome = coroutineScope {
        val mineRequest = async { session.authorized { api.myPins(it) } }
        val friendsRequest = async { session.authorized { api.friendsPins(it) } }

        val mine = mineRequest.await()
        val friends = friendsRequest.await()

        when {
            mine is ApiResult.Failure -> LoadPinsOutcome.Failure(mine.error.toPinError())
            friends is ApiResult.Failure -> LoadPinsOutcome.Failure(friends.error.toPinError())
            else -> LoadPinsOutcome.Success(
                (mine as ApiResult.Success).value.map { it.toMapPin(PinType.Mine) } +
                    (friends as ApiResult.Success).value.map { it.toMapPin(PinType.Friends) },
            )
        }
    }

    /**
     * 1. GET /me/friends (only if "with who" is filled)
     * 2. POST /media for each photo
     * 3. POST /pins
     */
    suspend fun createPin(pin: NewPin): CreatePinOutcome {
        var participantIds = emptyList<Long>()
        if (pin.withWho.isNotEmpty()) {
            val friends = when (val result = session.authorized { api.friends(it) }) {
                is ApiResult.Failure -> return CreatePinOutcome.Failure(result.error.toPinError())
                is ApiResult.Success -> result.value
            }
            val matches = pin.withWho.map { it to friends.findByName(it) }
            val unknown = matches.filter { it.second == null }.map { it.first }
            if (unknown.isNotEmpty()) return CreatePinOutcome.Failure(PinError.UnknownFriends(unknown))
            participantIds = matches.mapNotNull { it.second?.id }.distinct()
        }

        val resolved = places.resolve(pin.latitude, pin.longitude)

        val mediaIds = mutableListOf<String>()
        for (photoUri in pin.photoUris) {
            val jpeg = photos.toJpeg(photoUri)
            if (jpeg == null) {
                deleteUploads(mediaIds)
                return CreatePinOutcome.Failure(PinError.Photo)
            }
            when (val upload = session.authorized { api.uploadPinPhoto(it, jpeg) }) {
                is ApiResult.Failure -> {
                    deleteUploads(mediaIds)
                    return CreatePinOutcome.Failure(upload.error.toPinError())
                }

                is ApiResult.Success -> mediaIds += upload.value.id
            }
        }

        val body = CreatePinBody(
            title = pin.title,
            latitude = pin.latitude,
            longitude = pin.longitude,
            place = resolved?.place,
            countryCode = resolved?.countryCode,
            pinDate = pin.date,
            description = pin.description,
            participantIds = participantIds,
            mediaIds = mediaIds,
            visibility = pin.visibility.toApi(),
        )

        return when (val created = session.authorized { api.createPin(it, body) }) {
            is ApiResult.Failure -> {
                // After a timeout or a 5xx the pin may exist: only clean up when it was refused (4xx)
                val status = (created.error as? ApiError.Http)?.status
                if (status != null && status in 400..499) deleteUploads(mediaIds)
                CreatePinOutcome.Failure(created.error.toPinError())
            }

            is ApiResult.Success -> CreatePinOutcome.Success(created.value.toMapPin(PinType.Mine))
        }
    }

    /** Best effort: the backend also removes unused uploads by itself */
    private suspend fun deleteUploads(ids: List<String>) {
        ids.forEach {
            id -> session.authorized {
                api.deleteMedia(it, id)
            }
        }
    }
}

/** Pseudo first (unique), then first name if only one friend has it */
private fun List<FriendDto>.findByName(typed: String): FriendDto? {
    val wanted = typed.removePrefix("@").trim()
    return firstOrNull { it.pseudo.equals(wanted, ignoreCase = true) }
        ?: singleOrNull { it.name.equals(wanted, ignoreCase = true) }
}

private fun PinVisibility.toApi(): String = when (this) {
    PinVisibility.Friends -> "friends"
    PinVisibility.Private -> "private"
    PinVisibility.Public -> "public"
}

private fun PinDto.toMapPin(type: PinType) = MapPin(
    id = id.toString(),
    title = title,
    place = place.orEmpty(),
    latitude = latitude,
    longitude = longitude,
    type = type,
    photoCount = photos.size,
    timeAgo = timeAgo(createdAt),
    authorName = owner.name?.takeIf { it.isNotBlank() } ?: owner.pseudo,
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

private fun ApiError.toPinError(): PinError = when (this) {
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
