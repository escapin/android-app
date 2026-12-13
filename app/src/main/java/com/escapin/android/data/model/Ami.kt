package com.escapin.android.data.model

/**
 * Un ami de l'utilisateur, tel que la page Amis l'affiche.
 *
 * Correspondance avec le back (`GET /me/friends`) : [id] = `id`, [pseudo] = `pseudo`,
 * [nom] = `name` (ou le pseudo si l'ami n'a pas mis de prénom). [avatar] est l'URL de sa photo,
 * demandée à `GET /media/{id}` car le back ne donne que l'id du média.
 *
 * @param pseudo sans le « @ » (ex. `jules.surf`) : l'écran l'ajoute à l'affichage.
 * @param avatar URL de la photo de profil, ou `null` : l'avatar affiche alors les initiales.
 * @param activite ce que l'ami a fait en dernier, ou `null` s'il n'a encore rien publié.
 */
data class Ami(
    val id: String,
    val nom: String,
    val pseudo: String,
    val avatar: String? = null,
    val activite: ActiviteAmi? = null,
)

/**
 * Dernière activité d'un ami (ligne « a épinglé Calanque d'En-Vau · 2 h »). Le back n'a pas de
 * fil d'activité : c'est son dernier souvenir créé, pris dans `GET /me/friends/pins`.
 *
 * @param texte titre du souvenir épinglé (« Calanque d'En-Vau ») ; l'écran ajoute « a épinglé ».
 * @param quand moment de l'activité en millisecondes depuis 1970 (`System.currentTimeMillis()`).
 *   L'écran le transforme en « 2 h », « hier », « 3 j ».
 * @param photo URL de la vignette affichée à droite, ou `null` s'il n'y en a pas.
 */
data class ActiviteAmi(
    val texte: String,
    val quand: Long,
    val photo: String? = null,
)

/**
 * Une demande d'ami reçue, en attente d'une réponse (`GET /me/friend-requests`).
 *
 * @param amisEnCommun `null` : le back ne le calcule pas encore, la carte n'affiche que le pseudo.
 */
data class DemandeAmi(
    val id: String,
    val nom: String,
    val pseudo: String,
    val avatar: String? = null,
    val amisEnCommun: Int? = null,
)

/** Quand on accepte une demande, la personne devient un ami (sans activité pour l'instant). */
fun DemandeAmi.enAmi(): Ami = Ami(id = id, nom = nom, pseudo = pseudo, avatar = avatar)

/** Un utilisateur trouvé par la recherche de pseudo (`GET /users/search`). */
data class UtilisateurTrouve(
    val id: String,
    val nom: String,
    val pseudo: String,
    val avatar: String? = null,
)

/**
 * Le profil d'un autre utilisateur (`GET /users/{pseudo}`), affiché quand on ouvre un ami.
 *
 * Le back en donne moins que pour son propre profil : ni email, ni ville, ni chiffres.
 * Correspondance : [prenom] = `name`, [nom] = `surname`, [avatar] = `avatarMediaId`,
 * [banniere] = `bannerMediaId` (des URL valables 1 h).
 */
data class ProfilPublic(
    val pseudo: String,
    val prenom: String = "",
    val nom: String = "",
    val avatar: String? = null,
    val banniere: String? = null,
) {
    /** « Lina Bernard », ou le pseudo si la personne n'a rempli ni prénom ni nom. */
    val nomComplet: String
        get() = listOf(prenom, nom).filter { it.isNotBlank() }.joinToString(" ").ifBlank { pseudo }
}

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
            texte = "Calanque d’En-Vau",
            quand = maintenant - 2 * HEURE,
            photo = "https://picsum.photos/seed/envau/200/200",
        ),
    ),
    Ami(
        id = "tom",
        nom = "Tom",
        pseudo = "tom.rando",
        activite = ActiviteAmi(
            texte = "Lisbonne",
            quand = maintenant - 30 * HEURE,
            photo = "https://picsum.photos/seed/lisbonne/200/200",
        ),
    ),
    Ami(
        id = "sarah",
        nom = "Sarah",
        pseudo = "sarah.k",
        activite = ActiviteAmi(
            texte = "Lac de Braies",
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
