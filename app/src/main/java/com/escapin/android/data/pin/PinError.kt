package com.escapin.android.data.pin

/** Pin errors that the UI can display */

sealed interface PinError {
    data object Network : PinError
    data object RateLimited : PinError
    data object Server : PinError
    data object SessionExpired : PinError
    data object Photo : PinError
    data object FutureDate : PinError
    data object Rejected : PinError
    data object Unknown : PinError

    /** Names typed in "with who" that do not match exactly one friend */
    data class UnknownFriends(val names: List<String>) : PinError
}
