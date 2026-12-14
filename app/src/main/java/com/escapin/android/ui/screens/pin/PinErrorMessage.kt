package com.escapin.android.ui.screens.pin

import android.content.Context
import com.escapin.android.R
import com.escapin.android.data.pin.PinError

/** User message for each pin error */

fun PinError.message(context: Context): String = when (this) {
    PinError.Network -> context.getString(R.string.pin_error_network)
    PinError.RateLimited -> context.getString(R.string.pin_error_rate_limited)
    PinError.Server -> context.getString(R.string.pin_error_server)
    PinError.SessionExpired -> context.getString(R.string.pin_error_session_expired)
    PinError.Photo -> context.getString(R.string.pin_error_photo)
    PinError.FutureDate -> context.getString(R.string.pin_error_future_date)
    PinError.Rejected -> context.getString(R.string.pin_error_rejected)
    PinError.Unknown -> context.getString(R.string.pin_error_unknown)
    is PinError.UnknownFriends ->
        context.getString(R.string.pin_error_unknown_friends, names.joinToString(", "))
}
