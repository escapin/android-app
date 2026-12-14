package com.escapin.android.ui.screens.profil

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale

/** Pure helpers for the profile screens, with no Android code so they are easy to test */

internal const val PAYS_VISIBLES = 4

internal data class ChipsPays(val visibles: List<String>, val reste: Int)

internal fun chipsPays(pays: List<String>, max: Int = PAYS_VISIBLES): ChipsPays =
    ChipsPays(visibles = pays.take(max), reste = (pays.size - max).coerceAtLeast(0))

// SimpleDateFormat instead of java.time because the app supports API 24
internal fun formatMoisAnnee(isoMois: String): String {
    val date = try {
        SimpleDateFormat("yyyy-MM", Locale.US).apply { isLenient = false }.parse(isoMois.take(7))
    } catch (e: ParseException) {
        null
    } ?: return isoMois

    // Month name comes lowercase, so the first letter is capitalized by hand
    return SimpleDateFormat("MMMM yyyy", Locale.FRENCH).format(date)
        .replaceFirstChar { it.titlecase(Locale.FRENCH) }
}

internal fun ligneIdentite(pseudo: String, ville: String): String {
    return if (ville.isBlank()) "@$pseudo" else "@$pseudo, ${ville.trim()}"
}

// Must match the backend rules
internal fun pseudoValide(pseudo: String): Boolean {
    return Regex("^[\\p{L}0-9._-]{3,30}$").matches(pseudo)
}

// Kept simple on purpose, the backend does the real check
internal fun emailValide(email: String): Boolean {
    return Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email)
}
