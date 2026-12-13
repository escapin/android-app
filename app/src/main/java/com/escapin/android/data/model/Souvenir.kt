package com.escapin.android.data.model
import com.escapin.android.R
/**
 * Un souvenir : un lieu visité, avec ses photos et les personnes présentes.
 *
 * Les champs suivent ce que la page détail affiche. Quand l'appel au back sera branché, la
 * réponse JSON sera convertie en [Souvenir] ; l'écran, lui, ne changera pas.
 *
 * @param date date au format ISO `yyyy-MM-dd` (ex. `2026-08-12`), le format habituel d'une API.
 *   La mise en forme « 12 août 2026 » est faite par l'écran.
 * @param couverture URL de la grande photo affichée en haut de la page.
 * @param photos URL des photos de la galerie.
 */
data class Souvenir(
    val id: String,
    val titre: String,
    val lieu: String,
    val date: String,
    val avecQui: List<String>,
    val description: String,
    val couverture: String,
    val photos: List<String>,
    val favori: Boolean,
)

/** Faux souvenir pour les Previews et la démo, en attendant les données du back. */
val SouvenirExemple = Souvenir(
    id = "1",
    titre = "Mer remplie d’eau",
    lieu = "Santorin, Grèce",
    date = "2026-08-12",
    avecQui = listOf("Carine Lecomte"),
    description = "Une mer incroyablement bonne et chaude, avec une vue sur la caldeira qu’on n’est pas près d’oublier.",
    couverture = "android.resource://com.escapin.android/${R.drawable.santorin}",
    photos = listOf(
        "android.resource://com.escapin.android/${R.drawable.santorin}",
        "android.resource://com.escapin.android/${R.drawable.santorin}",
        "android.resource://com.escapin.android/${R.drawable.santorin}",
        "android.resource://com.escapin.android/${R.drawable.santorin}",
    ),
    favori = true,
)
