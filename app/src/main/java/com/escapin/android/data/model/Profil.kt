package com.escapin.android.data.model

import com.escapin.android.R

/** Profile of the signed-in user, Backend mapping: prenom = name, nom = surname, ville = homecity */

data class Profil(
    val id: String,
    val pseudo: String,
    val prenom: String,
    val nom: String,
    val email: String,
    val ville: String,
    val avatar: String? = null,
    val banniere: String? = null,
    val nbPins: Int = 0,
    val nbAmis: Int = 0,
    val pays: List<String> = emptyList(),
    val voyages: List<Voyage> = emptyList(),
) {
    val nomComplet: String get() = listOf(prenom, nom).filter { it.isNotBlank() }.joinToString(" ")

    /** Au moins un chiffre à montrer (pins, pays ou amis) : sinon la carte des chiffres est cachée. */
    val aDesChiffres: Boolean get() = nbPins > 0 || pays.isNotEmpty() || nbAmis > 0
}

/** A trip to the profile list; [mois] is ISO yyyy-MM */
data class Voyage(
    val id: String,
    val titre: String,
    val mois: String,
    val nbPins: Int,
    val photo: String,
)

// Fake profile for previews and demo

private val photoSantorin = "android.resource://com.escapin.android/${R.drawable.santorin}"

val ProfilExemple = Profil(
    // Id chosen so the avatar gets the yellow background of the mockup.
    id = "tamara.andorine",
    pseudo = "Tamara.Andorine",
    prenom = "Tamara",
    nom = "Andorine",
    email = "tamara.andorine@escapin.be",
    ville = "Bruxelles",
    avatar = null,
    banniere = "https://picsum.photos/seed/escapin-banniere/1200/600",
    nbPins = 39,
    nbAmis = 24,
    pays = listOf("Grèce", "Portugal", "Espagne", "Italie", "Croatie", "Maroc", "France", "Islande", "Norvège"),
    voyages = listOf(
        Voyage(id = "v1", titre = "Grèce - Cyclades", mois = "2026-08", nbPins = 12, photo = photoSantorin),
        Voyage(id = "v2", titre = "Portugal - Lisbonne", mois = "2026-05", nbPins = 8, photo = photoSantorin),
        Voyage(id = "v3", titre = "Espagne - Séville", mois = "2026-03", nbPins = 6, photo = photoSantorin),
        Voyage(id = "v4", titre = "Italie - Dolomites", mois = "2025-09", nbPins = 13, photo = photoSantorin),
    ),
)
