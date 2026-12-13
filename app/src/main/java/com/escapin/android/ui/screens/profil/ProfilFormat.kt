package com.escapin.android.ui.screens.profil

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale

// ─── Logique pure des pages Profil (testée dans ProfilTest) ─────────────
// Aucun import Compose ni Android ici : ces fonctions se testent sans téléphone.

/** Nombre de chips de pays affichées avant la chip « +5 ». */
internal const val PAYS_VISIBLES = 4

/**
 * Coupe la liste des pays pour les chips : les [max] premiers, et le nombre de pays restants
 * (la chip « +5 »). `reste` vaut 0 quand tout tient : pas de chip « +… » dans ce cas.
 */
internal data class ChipsPays(val visibles: List<String>, val reste: Int)

internal fun chipsPays(pays: List<String>, max: Int = PAYS_VISIBLES): ChipsPays =
    ChipsPays(visibles = pays.take(max), reste = (pays.size - max).coerceAtLeast(0))

/**
 * `2026-08` (ou `2026-08-12`) → `Août 2026`. Rend la chaîne telle quelle si elle est illisible,
 * plutôt que de faire planter l'écran.
 *
 * SimpleDateFormat plutôt que java.time, comme pour le souvenir : l'app démarre à l'API 24.
 */
internal fun formatMoisAnnee(isoMois: String): String {
    val date = try {
        SimpleDateFormat("yyyy-MM", Locale.US).apply { isLenient = false }.parse(isoMois.take(7))
    } catch (e: ParseException) {
        null
    } ?: return isoMois
    // « MMMM » = nom du mois (« août ») ; majuscule ajoutée à la main, comme sur la maquette.
    return SimpleDateFormat("MMMM yyyy", Locale.FRENCH).format(date)
        .replaceFirstChar { it.titlecase(Locale.FRENCH) }
}

/** Ligne sous le nom : « @Tamara.Andorine, Bruxelles », ou « @Tamara.Andorine » sans ville. */
internal fun ligneIdentite(pseudo: String, ville: String): String =
    if (ville.isBlank()) "@$pseudo" else "@$pseudo, ${ville.trim()}"

/**
 * Pseudo accepté : mêmes règles que le back (`RegisterValidator`) : 3 à 30 caractères, lettres
 * minuscules sans accent, chiffres, point et tiret bas. Pas d'espace, pour que « @pseudo » reste
 * un seul mot.
 */
internal fun pseudoValide(pseudo: String): Boolean =
    Regex("^[a-z0-9_.]{3,30}$").matches(pseudo)

/**
 * Email accepté : un « @ », quelque chose avant, et un domaine avec un point après. Volontairement
 * simple (le back fera la vraie vérification) ; pas `Patterns.EMAIL_ADDRESS` pour rester testable
 * sans Android.
 */
internal fun emailValide(email: String): Boolean =
    Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email)
