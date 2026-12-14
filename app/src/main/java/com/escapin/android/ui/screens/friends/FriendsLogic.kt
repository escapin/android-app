package com.escapin.android.ui.screens.friends

import com.escapin.android.data.model.Friend

/** Pure helpers of the friends page: time since, sorting and username cleanup */

internal data class TimeSince(val period: Period, val value: Int = 0) {
    enum class Period { Now, Minutes, Hours, Yesterday, Days, Weeks }
}

private const val MINUTE = 60 * 1000L

internal const val HOUR = 60 * MINUTE

internal const val DAY = 24 * HOUR

// A future date (phone clock behind the server) counts as just now
internal fun timeSince(time: Long, now: Long): TimeSince {
    val elapsed = now - time
    return when {
        elapsed < MINUTE -> TimeSince(TimeSince.Period.Now)
        elapsed < HOUR -> TimeSince(TimeSince.Period.Minutes, (elapsed / MINUTE).toInt())
        elapsed < DAY -> TimeSince(TimeSince.Period.Hours, (elapsed / HOUR).toInt())
        elapsed < 2 * DAY -> TimeSince(TimeSince.Period.Yesterday)
        elapsed < 7 * DAY -> TimeSince(TimeSince.Period.Days, (elapsed / DAY).toInt())
        else -> TimeSince(TimeSince.Period.Weeks, (elapsed / (7 * DAY)).toInt())
    }
}

internal fun sortByActivity(friends: List<Friend>): List<Friend> {
    return friends.sortedByDescending { it.activity?.time ?: Long.MIN_VALUE }
}

internal fun normalizeUsername(input: String): String = input.trim().removePrefix("@").trim()
