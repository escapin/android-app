package com.escapin.android.data.memory

import com.escapin.android.data.local.PinDao
import com.escapin.android.data.local.load
import com.escapin.android.data.local.save
import com.escapin.android.data.model.Memory
import com.escapin.android.data.network.ApiError
import com.escapin.android.data.network.ApiResult

/** Loads memories from the backend pins */

sealed interface MemoryResult {
    /** My memories, newest first, empty when the user has none yet */
    data class Success(val memories: List<Memory>) : MemoryResult

    data class Failed(val error: MemoryError) : MemoryResult
}

/** Errors of the memory pages, each one has a message in strings.xml */
enum class MemoryError {
    Network,
    Server,
    TooManyRequests,
    SessionExpired,
    /** The opened memory is not in my pins anymore */
    NotFound,
    Unknown,
}

/** Memory data from the backend, no route reads one pin so the list is loaded and searched */
class MemoryRepository(private val api: MemoryApi, private val cache: PinDao) {

    /** My memories, newest first, saved in the local database */
    suspend fun load(): MemoryResult = when (val response = api.myPins()) {
        is ApiResult.Success -> {
            cache.save(mine = true, response.value)
            MemoryResult.Success(response.value.map { it.toMemory() })
        }
        is ApiResult.Failure -> MemoryResult.Failed(response.error.toMemoryError())
    }

    /** Memories of the last successful load, empty if none was saved */
    suspend fun cached(): List<Memory> = cache.load(mine = true).map { it.toMemory() }
}

/** Backend pin to [Memory]: first photo is the cover, missing place or description become empty */
internal fun PinDto.toMemory(): Memory = Memory(
    id = id.toString(),
    title = title,
    place = place.orEmpty(),
    date = pinDate,
    withWho = participants.map { it.displayName() },
    description = description.orEmpty(),
    cover = photos.firstOrNull()?.url.orEmpty(),
    photos = photos.drop(1).map { it.url },
    favorite = favorite,
)

internal fun PersonDto.displayName(): String = name?.trim()?.takeIf { it.isNotEmpty() } ?: username

internal fun ApiError.toMemoryError(): MemoryError = when (this) {
    ApiError.Network -> MemoryError.Network
    ApiError.Unknown -> MemoryError.Unknown
    is ApiError.Http -> when {
        status == 401 -> MemoryError.SessionExpired
        status == 404 -> MemoryError.NotFound
        status == 429 -> MemoryError.TooManyRequests
        status >= 500 -> MemoryError.Server
        else -> MemoryError.Unknown
    }
}
