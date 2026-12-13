package com.escapin.android.data.network

import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException

/**
 * Transforms network responses into success or error for the code
 */

sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>
    data class Failure(val error: ApiError) : ApiResult<Nothing>
}

sealed interface ApiError {
    /** HTTP error response */
    data class Http(
        val status: Int,
        val code: String?,
        val fields: List<FieldError> = emptyList(),
    ) : ApiError

    /** No network connection, timeout or server unreachable */
    data object Network : ApiError

    /** Unreadable response or unexpected error */
    data object Unknown : ApiError
}

/** Error about a field in a response */
@Serializable
data class FieldError(val field: String, val code: String, val message: String)

/** JSON structure for an HTTP error */
@Serializable
internal data class ProblemDto(
    val status: Int = 0,
    val code: String? = null,
    val errors: List<FieldError>? = null,
)

private val problemJson = Json { ignoreUnknownKeys = true }

internal suspend fun HttpResponse.toHttpError(): ApiError.Http {
    val problem = try {
        problemJson.decodeFromString(ProblemDto.serializer(), bodyAsText())

    } catch (_: SerializationException) {
        null
    }

    return ApiError.Http(
        status = status.value,
        code = problem?.code,
        fields = problem?.errors.orEmpty(),
    )
}

internal suspend inline fun <reified T> apiCall(block: () -> HttpResponse): ApiResult<T> {
    try {
        val response = block()
        return if (response.status.isSuccess()) {
            ApiResult.Success(response.body<T>())
        } else {
            ApiResult.Failure(response.toHttpError())
        }

    } catch (e: CancellationException) {
        throw e

    } catch (_: IOException) {
        return ApiResult.Failure(ApiError.Network) // Ktor timeouts

    } catch (_: SerializationException) {
        return ApiResult.Failure(ApiError.Unknown)
    }
}