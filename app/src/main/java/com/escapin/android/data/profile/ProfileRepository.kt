package com.escapin.android.data.profile

import com.escapin.android.data.local.ProfileDao
import com.escapin.android.data.local.toEntity
import com.escapin.android.data.local.toProfile
import com.escapin.android.data.memory.PinDto
import com.escapin.android.data.model.Profile
import com.escapin.android.data.network.ApiError
import com.escapin.android.data.network.ApiResult
import com.escapin.android.ui.screens.profile.isValidEmail
import com.escapin.android.ui.screens.profile.isValidUsername
import java.util.Locale

/** Loads and saves the profile of the signed-in user */

/** Result of a profile action: the profile to show or the error */
sealed interface ProfileResult {
    data class Success(val profile: Profile) : ProfileResult
    data class Failed(val error: ProfileError) : ProfileResult
}

/** Errors of the profile page, each one has a message in strings.xml */
enum class ProfileError {
    Network,
    Server,
    TooManyRequests,
    SessionExpired,
    InvalidUsername,
    UsernameTaken,
    InvalidEmail,
    /** The backend answers 500 when the email belongs to another account */
    EmailMaybeTaken,
    ImageUnreadable,
    ImageTooLarge,
    Unknown,
}

/** Profile data from the backend: loads it and saves only the changed fields and images */
class ProfileRepository(
    private val api: ProfileApi,
    private val imageFileReader: ImageFileReader,
    private val cache: ProfileDao,
) {
    /** Loads the profile and saves it in the local database */
    suspend fun load(): ProfileResult {
        val dto = when (val response = api.myProfile()) {
            is ApiResult.Failure -> return ProfileResult.Failed(response.error.toProfileError())
            is ApiResult.Success -> response.value
        }
        // Friend and pin counts are a bonus, the page shows even if these calls fail
        val friendCount = (api.myFriends() as? ApiResult.Success)?.value?.size ?: 0
        val pins = (api.myPins() as? ApiResult.Success)?.value.orEmpty()

        val profile = toProfile(dto, friendCount = friendCount).copy(
            pinCount = pins.size,
            countries = visitedCountries(pins),
        )
        cache.replace(profile.toEntity())
        return ProfileResult.Success(profile)
    }

    /** Profile of the last successful load or save, null if none was saved */
    suspend fun cached(): Profile? = cache.get()?.toProfile()

    /** Saves [after] compared to [before], stats are kept from [before] since PATCH does not return them */
    suspend fun save(before: Profile, after: Profile): ProfileResult {
        var body = changedText(before, after)

        body.username?.let { username ->
            if (!isValidUsername(username)) return ProfileResult.Failed(ProfileError.InvalidUsername)
            isUsernameFree(before.username, username)?.let { return ProfileResult.Failed(it) }
        }
        body.email?.let { email ->
            if (!isValidEmail(email)) return ProfileResult.Failed(ProfileError.InvalidEmail)
        }

        // A picked photo has a content URI, the current image has a URL
        if (isNewImage(after.avatar) && after.avatar != before.avatar) {
            when (val upload = uploadImage(KIND_AVATAR, after.avatar!!)) {
                is Upload.Failed -> return ProfileResult.Failed(upload.error)
                is Upload.Ok -> body = body.copy(avatarMediaId = upload.id)
            }
        }
        if (isNewImage(after.banner) && after.banner != before.banner) {
            when (val upload = uploadImage(KIND_BANNER, after.banner!!)) {
                is Upload.Failed -> return ProfileResult.Failed(upload.error)
                is Upload.Ok -> body = body.copy(bannerMediaId = upload.id)
            }
        }

        if (body.isEmpty) return ProfileResult.Success(before)

        return when (val response = api.modifier(body)) {
            is ApiResult.Success -> {
                val saved = toProfile(response.value, friendCount = before.friendCount).copy(
                    pinCount = before.pinCount,
                    countries = before.countries,
                    trips = before.trips,
                )
                cache.replace(saved.toEntity())
                ProfileResult.Success(saved)
            }
            is ApiResult.Failure -> {
                val error = response.error
                // The backend does not handle duplicate emails yet: the database refuses and it answers 500
                val emailDuplicate = body.email != null && error is ApiError.Http && error.status >= 500
                ProfileResult.Failed(if (emailDuplicate) ProfileError.EmailMaybeTaken else error.toProfileError())
            }
        }
    }

    /** Null when the username is free, otherwise the error to show */
    private suspend fun isUsernameFree(old: String, newValue: String): ProfileError? {
        // Changing only the case of my own username is seen as taken by the backend
        if (newValue.equals(old, ignoreCase = true)) return null

        return when (val response = api.usernameAvailable(newValue)) {
            is ApiResult.Success -> if (response.value.available) null else ProfileError.UsernameTaken
            is ApiResult.Failure -> {
                val error = response.error
                // 422 = username reserved or refused by the backend
                if (error is ApiError.Http && error.status == 422) ProfileError.UsernameTaken else error.toProfileError()
            }
        }
    }

    private sealed interface Upload {
        data class Ok(val id: String) : Upload
        data class Failed(val error: ProfileError) : Upload
    }

    private suspend fun uploadImage(kind: String, address: String): Upload {
        val image = imageFileReader.read(address) ?: return Upload.Failed(ProfileError.ImageUnreadable)
        return when (val response = api.uploadImage(kind, image)) {
            is ApiResult.Success -> Upload.Ok(response.value.id)
            is ApiResult.Failure -> Upload.Failed(response.error.toProfileError())
        }
    }

    /** The backend puts the image URL in avatarMediaId, an id means the URL must be fetched */
    private suspend fun imageUrl(value: String?): String? = when {
        value.isNullOrBlank() -> null
        value.startsWith("http://") || value.startsWith("https://") -> value
        else -> (api.media(value) as? ApiResult.Success)?.value?.url
    }

    private suspend fun toProfile(dto: ProfileDto, friendCount: Int): Profile = Profile(
        id = dto.id.toString(),
        username = dto.username.orEmpty(),
        firstName = dto.name.orEmpty(),
        lastName = dto.surname.orEmpty(),
        email = dto.email.orEmpty(),
        city = dto.homeCity.orEmpty(),
        avatar = imageUrl(dto.avatarMediaId),
        banner = imageUrl(dto.bannerMediaId),
        friendCount = friendCount,
        // No endpoint yet for trips
        trips = emptyList(),
    )

    private companion object {
        const val KIND_AVATAR = "avatar"
        const val KIND_BANNER = "banner"
    }
}

/** Changed text fields in PATCH format, same values stay null, email is lowercased */
internal fun changedText(before: Profile, after: Profile): UpdateProfileBody {
    fun changed(old: String, newValue: String): String? = newValue.trim().takeIf { it != old }

    val email = after.email.trim().lowercase()
    return UpdateProfileBody(
        username = changed(before.username, after.username),
        name = changed(before.firstName, after.firstName),
        surname = changed(before.lastName, after.lastName),
        email = email.takeIf { it != before.email.lowercase() },
        homeCity = changed(before.city, after.city),
    )
}

/** Country names of my pins in French, the most visited first */
internal fun visitedCountries(pins: List<PinDto>): List<String> = pins
    .mapNotNull { pin -> pin.countryCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } }
    .groupingBy { it }
    .eachCount()
    .entries
    .sortedByDescending { it.value }
    .map { (code, _) ->
        Locale("", code).getDisplayCountry(Locale.FRENCH).replaceFirstChar { it.titlecase(Locale.FRENCH) }
    }

/** Image picked on the phone, as opposed to the URL of the current image */
internal fun isNewImage(address: String?): Boolean =
    address != null && !address.startsWith("http://") && !address.startsWith("https://")

internal fun ApiError.toProfileError(): ProfileError = when (this) {
    ApiError.Network -> ProfileError.Network
    ApiError.Unknown -> ProfileError.Unknown
    is ApiError.Http -> when {
        status == 401 -> ProfileError.SessionExpired
        status == 429 -> ProfileError.TooManyRequests
        status == 413 || code == "image_dimensions_too_large" -> ProfileError.ImageTooLarge
        status == 415 || code == "unsupported_image_type" -> ProfileError.ImageUnreadable
        status >= 500 -> ProfileError.Server
        else -> ProfileError.Unknown
    }
}
