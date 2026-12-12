package com.escapin.android.data.model

/**
 * Un ami de l'utilisateur, tel que la page Amis l'affiche.
 *
 * @param pseudo sans le « @ » (ex. `jules.surf`) : l'écran l'ajoute à l'affichage.
 * @param activite ce que l'ami a fait en dernier, ou `null` s'il n'a encore rien publié.
 */
data class Ami(
    val id: String,
    val nom: String,
    val pseudo: String,
    val activite: ActiviteAmi? = null,
)

/**
 * Dernière activité d'un ami (ligne « a épinglé Calanque d'En-Vau · 2 h »).
 *
 * @param texte phrase déjà rédigée par le back (« a épinglé Calanque d'En-Vau »).
 * @param quand moment de l'activité en millisecondes depuis 1970 (`System.currentTimeMillis()`).
 *   L'écran le transforme en « 2 h », « hier », « 3 j ».
 * @param photo URL de la vignette affichée à droite, ou `null` s'il n'y en a pas.
 */
data class ActiviteAmi(
    val texte: String,
    val quand: Long,
    val photo: String? = null,
)

/** Une demande d'ami reçue, en attente d'une réponse. */
data class DemandeAmi(
    val id: String,
    val nom: String,
    val pseudo: String,
    val amisEnCommun: Int,
)

/** Quand on accepte une demande, la personne devient un ami (sans activité pour l'instant). */
fun DemandeAmi.enAmi(): Ami = Ami(id = id, nom = nom, pseudo = pseudo)

// ─── Fausses données pour les Previews et la démo, en attendant le back ───

private const val HEURE = 60 * 60 * 1000L
private const val JOUR = 24 * HEURE

// Calculé au lancement : « 2 h » reste « 2 h » quel que soit le jour où on ouvre la démo.
private val maintenant = System.currentTimeMillis()

val AmisExemple = listOf(
    Ami(
        id = "lina",
        nom = "Lina",
        pseudo = "lina.b",
        activite = ActiviteAmi(
            texte = "a épinglé Calanque d’En-Vau",
            quand = maintenant - 2 * HEURE,
            photo = "https://picsum.photos/seed/envau/200/200",
        ),
    ),
    Ami(
        id = "tom",
        nom = "Tom",
        pseudo = "tom.rando",
        activite = ActiviteAmi(
            texte = "a ajouté 6 photos à Lisbonne",
            quand = maintenant - 30 * HEURE,
            photo = "https://picsum.photos/seed/lisbonne/200/200",
        ),
    ),
    Ami(
        id = "sarah",
        nom = "Sarah",
        pseudo = "sarah.k",
        activite = ActiviteAmi(
            texte = "a épinglé Lac de Braies",
            quand = maintenant - 3 * JOUR,
            photo = "https://picsum.photos/seed/braies/200/200",
        ),
    ),
    Ami(id = "carine", nom = "Carine Lecomte", pseudo = "carine.l"),
)

val DemandesExemple = listOf(
    DemandeAmi(id = "jules", nom = "Jules Martin", pseudo = "jules.surf", amisEnCommun = 3),
    DemandeAmi(id = "ines", nom = "Inès Morel", pseudo = "ines.voyage", amisEnCommun = 1),
)
