package com.escapin.android.data.pin

import com.escapin.android.data.auth.SessionManager
import com.escapin.android.data.local.PinDao
import com.escapin.android.data.local.load
import com.escapin.android.data.local.save
import com.escapin.android.data.map.MapPin
import com.escapin.android.data.map.PinType
import com.escapin.android.data.memory.PinDto
import com.escapin.android.data.network.ApiError
import com.escapin.android.data.network.ApiResult
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** Loads and creates pins, including photo upload, and keeps the last loaded pins for offline use */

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
    private val cache: PinDao,
) {
    /** GET /me/pins + GET /me/friends/pins, saved in the local database when both succeed */
    suspend fun loadPins(): LoadPinsOutcome = coroutineScope {
        val mineRequest = async { session.authorized { api.myPins(it) } }
        val friendsRequest = async { session.authorized { api.friendsPins(it) } }

        val mine = mineRequest.await()
        val friends = friendsRequest.await()

        when {
            mine is ApiResult.Failure -> LoadPinsOutcome.Failure(mine.error.toPinError())
            friends is ApiResult.Failure -> LoadPinsOutcome.Failure(friends.error.toPinError())
            else -> {
                val minePins = (mine as ApiResult.Success).value
                val friendsPins = (friends as ApiResult.Success).value
                cache.save(mine = true, minePins)
                cache.save(mine = false, friendsPins)
                LoadPinsOutcome.Success(mapPins(minePins, friendsPins))
            }
        }
    }

    /** Pins of the last successful load, empty if none was saved */
    suspend fun cachedPins(): List<MapPin> = mapPins(cache.load(mine = true), cache.load(mine = false))

    private fun mapPins(mine: List<PinDto>, friends: List<PinDto>): List<MapPin> =
        mine.map { it.toMapPin(PinType.Mine) } + friends.map { it.toMapPin(PinType.Friends) }

    /** Gets friends if needed, uploads the photos, then creates the pin */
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
