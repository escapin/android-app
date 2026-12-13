package com.escapin.android.data.model

import com.escapin.android.R

/**
 * Le profil de l'utilisateur connecté, tel que la page Profil l'affiche.
 *
 * Les cinq champs modifiables (pseudo, prénom, nom, email, ville) et les deux images sont ceux de
 * la page « Modifier le profil ». Les chiffres, les pays et les voyages sont calculés par le back :
 * l'utilisateur ne les modifie pas.
 *
 * Correspondance avec le back (`GET /users/me`) : [id] = `id`, [prenom] = `name`, [nom] = `surname`,
 * [ville] = `homeCity`, [avatar] = `avatarMediaId`, [banniere] = `bannerMediaId` (des URL).
 * Le back ne donne pas encore [nbPins], [pays] ni [voyages] : ils restent vides.
 *
 * @param pseudo sans le « @ » (ex. `Tamara.Andorine`) : l'écran l'ajoute à l'affichage.
 * @param avatar URL de la photo de profil, ou `null` : l'avatar affiche alors les initiales.
 * @param banniere URL de la grande image en haut de la page, ou `null` : fond uni à la place.
 * @param pays pays visités, du plus récent au plus ancien (les chips sous les chiffres).
 */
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
    /** « Tamara Andorine » : prénom puis nom, sans espace en trop si l'un des deux est vide. */
    val nomComplet: String get() = listOf(prenom, nom).filter { it.isNotBlank() }.joinToString(" ")

    /** Au moins un chiffre à montrer (pins, pays ou amis) : sinon la carte des chiffres est cachée. */
    val aDesChiffres: Boolean get() = nbPins > 0 || pays.isNotEmpty() || nbAmis > 0
}

/**
 * Un voyage de la liste « Mes voyages ».
 *
 * @param mois mois du voyage au format ISO `yyyy-MM` (ex. `2026-08`). La mise en forme
 *   « Août 2026 » est faite par l'écran.
 * @param photo URL de la vignette.
 */
data class Voyage(
    val id: String,
    val titre: String,
    val mois: String,
    val nbPins: Int,
    val photo: String,
)

// ─── Faux profil pour les Previews et la démo, en attendant le back ───

private val photoSantorin = "android.resource://com.escapin.android/${R.drawable.santorin}"

val ProfilExemple = Profil(
    // Identifiant choisi pour que l'avatar tombe sur le fond jaune de la maquette.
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
