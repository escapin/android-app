package com.escapin.android.data.profil

import com.escapin.android.data.model.Profil
import com.escapin.android.data.network.ApiError
import com.escapin.android.data.network.ApiResult
import com.escapin.android.ui.screens.profil.emailValide
import com.escapin.android.ui.screens.profil.pseudoValide

/** Résultat d'une action de la page Profil : le profil à afficher, ou ce qui a échoué. */
sealed interface ProfilResultat {
    data class Succes(val profil: Profil) : ProfilResultat
    data class Echec(val erreur: ProfilErreur) : ProfilResultat
}

/** Ce qui peut échouer sur la page Profil. Chaque cas a son message dans strings.xml. */
enum class ProfilErreur {
    Reseau,
    Serveur,
    TropDeRequetes,
    SessionExpiree,
    PseudoInvalide,
    PseudoPris,
    EmailInvalide,
    /** Le back répond 500 quand l'email appartient déjà à un autre compte. */
    EmailPeutEtrePris,
    ImageIllisible,
    ImageTropGrande,
    Inconnue,
}

/**
 * Relie la page Profil au back :
 * - [charger] : `GET /users/me` + `GET /me/friends` (pour le nombre d'amis) ;
 * - [enregistrer] : vérifie le pseudo, envoie les nouvelles images (`POST /media`) puis
 *   `PATCH /users/me/change-data` avec uniquement ce qui a changé.
 *
 * Le back ne fournit pas encore les pins, les pays ni les voyages : ils restent vides, et la page
 * ne les affiche pas.
 */
class ProfilRepository(
    private val api: ProfilApi,
    private val lecteurImage: LecteurImage,
) {
    suspend fun charger(): ProfilResultat {
        val dto = when (val reponse = api.monProfil()) {
            is ApiResult.Failure -> return ProfilResultat.Echec(reponse.error.versProfilErreur())
            is ApiResult.Success -> reponse.value
        }
        // Le nombre d'amis est un bonus : si l'appel échoue, la page s'affiche quand même.
        val nbAmis = (api.mesAmis() as? ApiResult.Success)?.value?.size ?: 0

        return ProfilResultat.Succes(versProfil(dto, nbAmis = nbAmis))
    }

    /**
     * Enregistre [apres] (la copie modifiée par l'écran) par rapport à [avant] (le profil affiché).
     * Rend le profil renvoyé par le back, avec les chiffres de [avant] (le PATCH ne les renvoie pas).
     */
    suspend fun enregistrer(avant: Profil, apres: Profil): ProfilResultat {
        var body = changementsTexte(avant, apres)

        body.pseudo?.let { pseudo ->
            if (!pseudoValide(pseudo)) return ProfilResultat.Echec(ProfilErreur.PseudoInvalide)
            verifierPseudoLibre(avant.pseudo, pseudo)?.let { return ProfilResultat.Echec(it) }
        }
        body.email?.let { email ->
            if (!emailValide(email)) return ProfilResultat.Echec(ProfilErreur.EmailInvalide)
        }

        // Une photo choisie dans le sélecteur a une adresse content://… ; l'image actuelle, une URL.
        if (estNouvelleImage(apres.avatar) && apres.avatar != avant.avatar) {
            when (val envoi = envoyerImage(KIND_AVATAR, apres.avatar!!)) {
                is Envoi.Echec -> return ProfilResultat.Echec(envoi.erreur)
                is Envoi.Ok -> body = body.copy(avatarMediaId = envoi.id)
            }
        }
        if (estNouvelleImage(apres.banniere) && apres.banniere != avant.banniere) {
            when (val envoi = envoyerImage(KIND_BANNIERE, apres.banniere!!)) {
                is Envoi.Echec -> return ProfilResultat.Echec(envoi.erreur)
                is Envoi.Ok -> body = body.copy(bannerMediaId = envoi.id)
            }
        }

        if (body.estVide) return ProfilResultat.Succes(avant) // rien n'a changé : pas d'appel

        return when (val reponse = api.modifier(body)) {
            is ApiResult.Success -> ProfilResultat.Succes(
                versProfil(reponse.value, nbAmis = avant.nbAmis).copy(
                    nbPins = avant.nbPins,
                    pays = avant.pays,
                    voyages = avant.voyages,
                ),
            )
            is ApiResult.Failure -> {
                val erreur = reponse.error
                // Le back ne gère pas encore le doublon d'email : la base refuse et il répond 500.
                val emailDoublon = body.email != null && erreur is ApiError.Http && erreur.status >= 500
                ProfilResultat.Echec(if (emailDoublon) ProfilErreur.EmailPeutEtrePris else erreur.versProfilErreur())
            }
        }
    }

    /** `null` si le pseudo est libre, sinon l'erreur à afficher. */
    private suspend fun verifierPseudoLibre(ancien: String, nouveau: String): ProfilErreur? {
        // Changer seulement les majuscules de son propre pseudo : le back le voit comme « pris » (par soi).
        if (nouveau.equals(ancien, ignoreCase = true)) return null

        return when (val reponse = api.pseudoDisponible(nouveau)) {
            is ApiResult.Success -> if (reponse.value.available) null else ProfilErreur.PseudoPris
            is ApiResult.Failure -> {
                val erreur = reponse.error
                // 422 = pseudo réservé (admin…) ou refusé par le back.
                if (erreur is ApiError.Http && erreur.status == 422) ProfilErreur.PseudoPris else erreur.versProfilErreur()
            }
        }
    }

    private sealed interface Envoi {
        data class Ok(val id: String) : Envoi
        data class Echec(val erreur: ProfilErreur) : Envoi
    }

    private suspend fun envoyerImage(kind: String, adresse: String): Envoi {
        val image = lecteurImage.lire(adresse) ?: return Envoi.Echec(ProfilErreur.ImageIllisible)
        return when (val reponse = api.envoyerImage(kind, image)) {
            is ApiResult.Success -> Envoi.Ok(reponse.value.id)
            is ApiResult.Failure -> Envoi.Echec(reponse.error.versProfilErreur())
        }
    }

    /** Le back met l'URL de l'image dans `avatarMediaId` ; si c'est un id, on demande l'URL. */
    private suspend fun urlImage(valeur: String?): String? = when {
        valeur.isNullOrBlank() -> null
        valeur.startsWith("http://") || valeur.startsWith("https://") -> valeur
        else -> (api.media(valeur) as? ApiResult.Success)?.value?.url
    }

    private suspend fun versProfil(dto: ProfilDto, nbAmis: Int): Profil = Profil(
        id = dto.id.toString(),
        pseudo = dto.pseudo.orEmpty(),
        prenom = dto.name.orEmpty(),
        nom = dto.surname.orEmpty(),
        email = dto.email.orEmpty(),
        ville = dto.homeCity.orEmpty(),
        avatar = urlImage(dto.avatarMediaId),
        banniere = urlImage(dto.bannerMediaId),
        nbAmis = nbAmis,
        // Pas encore d'endpoint pour les pins, les pays et les voyages.
        nbPins = 0,
        pays = emptyList(),
        voyages = emptyList(),
    )

    private companion object {
        const val KIND_AVATAR = "avatar"
        const val KIND_BANNIERE = "banner"
    }
}

/**
 * Les champs texte qui ont changé entre [avant] et [apres], au format du PATCH. Un champ identique
 * reste `null` (non envoyé). L'email est mis en minuscules, comme à l'inscription.
 */
internal fun changementsTexte(avant: Profil, apres: Profil): ModificationProfilBody {
    fun changement(ancien: String, nouveau: String): String? = nouveau.trim().takeIf { it != ancien }

    val email = apres.email.trim().lowercase()
    return ModificationProfilBody(
        pseudo = changement(avant.pseudo, apres.pseudo),
        name = changement(avant.prenom, apres.prenom),
        surname = changement(avant.nom, apres.nom),
        email = email.takeIf { it != avant.email.lowercase() },
        homeCity = changement(avant.ville, apres.ville),
    )
}

/** Image choisie sur le téléphone (`content://…`), par opposition à l'URL de l'image actuelle. */
internal fun estNouvelleImage(adresse: String?): Boolean =
    adresse != null && !adresse.startsWith("http://") && !adresse.startsWith("https://")

internal fun ApiError.versProfilErreur(): ProfilErreur = when (this) {
    ApiError.Network -> ProfilErreur.Reseau
    ApiError.Unknown -> ProfilErreur.Inconnue
    is ApiError.Http -> when {
        status == 401 -> ProfilErreur.SessionExpiree
        status == 429 -> ProfilErreur.TropDeRequetes
        status == 413 || code == "image_dimensions_too_large" -> ProfilErreur.ImageTropGrande
        status == 415 || code == "unsupported_image_type" -> ProfilErreur.ImageIllisible
        status >= 500 -> ProfilErreur.Serveur
        else -> ProfilErreur.Inconnue
    }
}
