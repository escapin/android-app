package com.escapin.android.data.model

/** A friend as shown on the Friends page; [pseudo] has no @ prefix */

data class Ami(
    val id: String,
    val nom: String,
    val pseudo: String,
    val avatar: String? = null,
    val activite: ActiviteAmi? = null,
)

/** Last activity of a friend; [quand] is epoch milliseconds */
data class ActiviteAmi(
    val texte: String,
    val quand: Long,
    val photo: String? = null,
)


/** A received friend request, waiting for an answer */
data class DemandeAmi(
    val id: String,
    val nom: String,
    val pseudo: String,
    val avatar: String? = null,
    val amisEnCommun: Int? = null,
)

/** When a request is accepted, the person becomes a friend with no activity yet */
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

// Fake data for previews and demo

private const val HEURE = 60 * 60 * 1000L
private const val JOUR = 24 * HEURE

// Computed once at launch so relative times look the same on any day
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
