package com.escapin.android.ui.screens.profile

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale

/** Pure helpers for the profile screens, with no Android code so they are easy to test */

internal const val VISIBLE_COUNTRIES = 4

internal data class CountryChips(val visible: List<String>, val remaining: Int)

internal fun countryChips(countries: List<String>, max: Int = VISIBLE_COUNTRIES): CountryChips =
    CountryChips(visible = countries.take(max), remaining = (countries.size - max).coerceAtLeast(0))

// SimpleDateFormat instead of java.time because the app supports API 24
internal fun formatMonthYear(isoMonth: String): String {
    val date = try {
        SimpleDateFormat("yyyy-MM", Locale.US).apply { isLenient = false }.parse(isoMonth.take(7))
    } catch (e: ParseException) {
        null
    } ?: return isoMonth

    // French on purpose like all the app text, month names come lowercase so the first letter is fixed by hand
    return SimpleDateFormat("MMMM yyyy", Locale.FRENCH).format(date)
        .replaceFirstChar { it.titlecase(Locale.FRENCH) }
}

internal fun identityLine(username: String, city: String): String {
    return if (city.isBlank()) "@$username" else "@$username, ${city.trim()}"
}

// Must match the backend rules
internal fun isValidUsername(username: String): Boolean =
    Regex("^[a-z0-9_.]{3,30}$").matches(username)

// Kept simple on purpose, the backend does the real check
internal fun isValidEmail(email: String): Boolean {
    return Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email)
}
