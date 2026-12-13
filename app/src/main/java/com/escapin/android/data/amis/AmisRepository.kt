package com.escapin.android.data.amis

import com.escapin.android.data.model.ActiviteAmi
import com.escapin.android.data.model.Ami
import com.escapin.android.data.model.DemandeAmi
import com.escapin.android.data.model.ProfilPublic
import com.escapin.android.data.model.UtilisateurTrouve
import com.escapin.android.data.network.ApiError
import com.escapin.android.data.network.ApiResult
import com.escapin.android.data.souvenir.PinDto
import com.escapin.android.ui.screens.amis.normaliserPseudo
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

/** Ce qui peut échouer sur la page Amis et le profil d'un ami. Chaque cas a son message dans strings.xml. */
enum class AmisErreur {
    Reseau,
    Serveur,
    TropDeRequetes,
    SessionExpiree,
    /** La demande, l'ami ou le profil n'existe plus (404). */
    Introuvable,
    Inconnue,
}

/** Résultat du chargement de la page Amis. */
sealed interface AmisResultat {
    data class Succes(val amis: List<Ami>, val demandes: List<DemandeAmi>) : AmisResultat
    data class Echec(val erreur: AmisErreur) : AmisResultat
}

sealed interface RechercheResultat {
    data class Succes(val utilisateurs: List<UtilisateurTrouve>) : RechercheResultat
    data class Echec(val erreur: AmisErreur) : RechercheResultat
}

/** Résultat de l'envoi d'une demande d'ami. */
sealed interface EnvoiDemandeResultat {
    /** La demande est partie : l'autre doit l'accepter. */
    data object Envoyee : EnvoiDemandeResultat

    /** L'autre m'avait déjà envoyé une demande : le back nous a directement rendus amis. */
    data object DevenusAmis : EnvoiDemandeResultat

    data object DejaEnvoyee : EnvoiDemandeResultat
    data object DejaAmis : EnvoiDemandeResultat

    /** Personne n'a ce pseudo (ajout en tapant le pseudo complet). */
    data object PseudoInconnu : EnvoiDemandeResultat

    data class Echec(val erreur: AmisErreur) : EnvoiDemandeResultat
}

sealed interface ProfilPublicResultat {
    data class Succes(val profil: ProfilPublic) : ProfilPublicResultat
    data class Echec(val erreur: AmisErreur) : ProfilPublicResultat
}

/**
 * Relie la page Amis et le profil d'un ami au back.
 *
 * - [charger] : `GET /me/friends` + `GET /me/friend-requests`, plus `GET /me/friends/pins` pour
 *   la dernière activité de chaque ami (un bonus : si l'appel échoue, la liste s'affiche quand
 *   même) et `GET /media/{id}` pour les avatars (le back ne donne que leur id).
 * - [rechercher], [envoyerDemande], [ajouterParPseudo] : ajout d'un ami. Le back veut l'id de
 *   l'utilisateur, pas son pseudo : on passe par la recherche.
 * - [accepter], [refuser], [retirer] : `null` si tout s'est bien passé, sinon l'erreur.
 * - [profilPublic] : `GET /users/{pseudo}`, gardé 30 min en mémoire car le back n'en autorise
 *   que 5 toutes les 5 minutes.
 *
 * @param maintenant horloge, remplaçable dans les tests.
 */
class AmisRepository(
    private val api: AmisApi,
    private val maintenant: () -> Long = System::currentTimeMillis,
) {
    private class EnCache<T>(val valeur: T, val le: Long)

    /** Id du média → URL. Les URL du back sont valables 1 h : on les garde 45 min. */
    private val avatars = ConcurrentHashMap<String, EnCache<String>>()

    /** Pseudo (en minuscules) → profil public. */
    private val profils = ConcurrentHashMap<String, EnCache<ProfilPublic>>()

    /** Les amis du dernier chargement, pour afficher tout de suite le début de leur profil. */
    @Volatile
    private var derniersAmis: List<Ami> = emptyList()

    suspend fun charger(): AmisResultat = coroutineScope {
        val amisAsync = async { api.mesAmis() }
        val demandesAsync = async { api.demandesRecues() }
        val pinsAsync = async { api.pinsDesAmis() }

        val amisDto = when (val r = amisAsync.await()) {
            is ApiResult.Failure -> return@coroutineScope AmisResultat.Echec(r.error.versAmisErreur())
            is ApiResult.Success -> r.value
        }
        val demandesDto = when (val r = demandesAsync.await()) {
            is ApiResult.Failure -> return@coroutineScope AmisResultat.Echec(r.error.versAmisErreur())
            is ApiResult.Success -> r.value
        }
        val activites = (pinsAsync.await() as? ApiResult.Success)?.value?.let(::dernieresActivites).orEmpty()

        val urls = urlsAvatars((amisDto + demandesDto).mapNotNull { it.avatarMediaId })
        val amis = amisDto.map { dto ->
            Ami(
                id = dto.id.toString(),
                nom = dto.nomAffiche(),
                pseudo = dto.pseudo,
                avatar = dto.avatarMediaId?.let { urls[it] },
                activite = activites[dto.id],
            )
        }
        val demandes = demandesDto.map { dto ->
            DemandeAmi(
                id = dto.id.toString(),
                nom = dto.nomAffiche(),
                pseudo = dto.pseudo,
                avatar = dto.avatarMediaId?.let { urls[it] },
            )
        }
        derniersAmis = amis
        AmisResultat.Succes(amis = amis, demandes = demandes)
    }

    /** [requete] doit déjà être validée par [requeteRecherche]. */
    suspend fun rechercher(requete: String): RechercheResultat = when (val r = api.rechercher(requete)) {
        is ApiResult.Failure -> RechercheResultat.Echec(r.error.versAmisErreur())
        is ApiResult.Success -> {
            val urls = urlsAvatars(r.value.mapNotNull { it.avatarMediaId })
            RechercheResultat.Succes(
                r.value.map { dto ->
                    UtilisateurTrouve(
                        id = dto.id.toString(),
                        nom = dto.nomAffiche(),
                        pseudo = dto.pseudo,
                        avatar = dto.avatarMediaId?.let { urls[it] },
                    )
                },
            )
        }
    }

    suspend fun envoyerDemande(id: String): EnvoiDemandeResultat {
        val idBack = id.toLongOrNull() ?: return EnvoiDemandeResultat.Echec(AmisErreur.Introuvable)
        return when (val r = api.envoyerDemande(idBack)) {
            is ApiResult.Success ->
                if (r.value.outcome == "ACCEPTED") EnvoiDemandeResultat.DevenusAmis else EnvoiDemandeResultat.Envoyee
            is ApiResult.Failure -> {
                val erreur = r.error
                when {
                    erreur is ApiError.Http && erreur.code == "already_friends" -> EnvoiDemandeResultat.DejaAmis
                    erreur is ApiError.Http && erreur.code == "request_already_sent" -> EnvoiDemandeResultat.DejaEnvoyee
                    else -> EnvoiDemandeResultat.Echec(erreur.versAmisErreur())
                }
            }
        }
    }

    /**
     * Ajout en tapant le pseudo complet : cherche l'utilisateur qui a exactement ce pseudo,
     * puis lui envoie la demande. Rend aussi l'utilisateur trouvé (pour le message).
     */
    suspend fun ajouterParPseudo(pseudo: String): Pair<UtilisateurTrouve?, EnvoiDemandeResultat> {
        val requete = (requeteRecherche(pseudo) as? RequeteRecherche.Valide)?.texte
            ?: return null to EnvoiDemandeResultat.PseudoInconnu
        val trouves = when (val r = rechercher(requete)) {
            is RechercheResultat.Echec -> return null to EnvoiDemandeResultat.Echec(r.erreur)
            is RechercheResultat.Succes -> r.utilisateurs
        }
        val cible = trouves.firstOrNull { it.pseudo.equals(requete, ignoreCase = true) }
            ?: return null to EnvoiDemandeResultat.PseudoInconnu
        return cible to envoyerDemande(cible.id)
    }

    suspend fun accepter(id: String): AmisErreur? = action(id) { api.accepterDemande(it) }

    suspend fun refuser(id: String): AmisErreur? = action(id) { api.refuserDemande(it) }

    suspend fun retirer(id: String): AmisErreur? = action(id) { api.retirerAmi(it) }

    private suspend fun action(id: String, appel: suspend (Long) -> ApiResult<Unit>): AmisErreur? {
        val idBack = id.toLongOrNull() ?: return AmisErreur.Introuvable
        return when (val r = appel(idBack)) {
            is ApiResult.Success -> null
            is ApiResult.Failure -> r.error.versAmisErreur()
        }
    }

    /**
     * Début du profil d'un ami, tiré de la liste d'amis (prénom, avatar), à afficher pendant
     * le chargement du profil complet. `null` si ce n'est pas un ami de la dernière liste.
     */
    fun apercu(pseudo: String): ProfilPublic? {
        profils[pseudo.lowercase()]?.let { return it.valeur }
        val ami = derniersAmis.firstOrNull { it.pseudo.equals(pseudo, ignoreCase = true) } ?: return null
        return ProfilPublic(
            pseudo = ami.pseudo,
            prenom = if (ami.nom != ami.pseudo) ami.nom else "",
            avatar = ami.avatar,
        )
    }

    suspend fun profilPublic(pseudo: String): ProfilPublicResultat {
        val cle = pseudo.lowercase()
        profils[cle]?.takeIf { maintenant() - it.le < DUREE_PROFIL }?.let { return ProfilPublicResultat.Succes(it.valeur) }

        return when (val r = api.profilPublic(pseudo)) {
            is ApiResult.Failure -> ProfilPublicResultat.Echec(r.error.versAmisErreur())
            is ApiResult.Success -> {
                val dto = r.value
                val profil = ProfilPublic(
                    pseudo = dto.pseudo?.takeIf { it.isNotBlank() } ?: pseudo,
                    prenom = dto.name?.trim().orEmpty(),
                    nom = dto.surname?.trim().orEmpty(),
                    avatar = urlImage(dto.avatarMediaId),
                    banniere = urlImage(dto.bannerMediaId),
                )
                profils[cle] = EnCache(profil, maintenant())
                ProfilPublicResultat.Succes(profil)
            }
        }
    }

    /** Le back met l'URL dans `avatarMediaId` ; si c'est un id (back pas à jour), on demande l'URL. */
    private suspend fun urlImage(valeur: String?): String? = when {
        valeur.isNullOrBlank() -> null
        valeur.startsWith("http://") || valeur.startsWith("https://") -> valeur
        else -> urlsAvatars(listOf(valeur))[valeur]
    }

    /** URL de chaque média (vignette si elle existe), en parallèle. Un média introuvable est ignoré. */
    private suspend fun urlsAvatars(ids: List<String>): Map<String, String> = coroutineScope {
        val now = maintenant()
        ids.distinct()
            .map { id ->
                async {
                    val enCache = avatars[id]?.takeIf { now - it.le < DUREE_AVATAR }?.valeur
                    val url = enCache ?: (api.media(id) as? ApiResult.Success)?.value
                        ?.let { it.thumbnailUrl ?: it.url }
                        ?.also { avatars[id] = EnCache(it, now) }
                    url?.let { id to it }
                }
            }
            .awaitAll()
            .filterNotNull()
            .toMap()
    }

    private companion object {
        const val DUREE_AVATAR = 45 * 60 * 1000L
        const val DUREE_PROFIL = 30 * 60 * 1000L
    }
}

// ─── Logique pure (testée dans AmisRepositoryTest) ──────────

/** Ce que la barre de recherche peut envoyer au back. */
sealed interface RequeteRecherche {
    data object Vide : RequeteRecherche

    /** 1 caractère : le back renverrait une liste vide. */
    data object TropCourte : RequeteRecherche

    /** Caractère impossible dans un pseudo, ou plus de 30 caractères. */
    data object Invalide : RequeteRecherche

    data class Valide(val texte: String) : RequeteRecherche
}

/**
 * Valide la saisie de recherche avec les règles du back : un pseudo ne contient que
 * `a-z 0-9 . _` (30 caractères max, voir `pseudoValide`) et la recherche demande au moins
 * 2 caractères. Le « @ » et les espaces autour sont enlevés, les majuscules ignorées (le back
 * compare en minuscules).
 */
fun requeteRecherche(saisie: String): RequeteRecherche {
    val texte = normaliserPseudo(saisie).lowercase()
    return when {
        texte.isEmpty() -> RequeteRecherche.Vide
        texte.length > PSEUDO_MAX || !Regex("^[a-z0-9_.]+$").matches(texte) -> RequeteRecherche.Invalide
        texte.length < RECHERCHE_MIN -> RequeteRecherche.TropCourte
        else -> RequeteRecherche.Valide(texte)
    }
}

private const val PSEUDO_MAX = 30
private const val RECHERCHE_MIN = 2

/** Prénom, ou le pseudo si la personne n'a pas mis de prénom. */
internal fun UtilisateurDto.nomAffiche(): String = name?.trim()?.takeIf { it.isNotEmpty() } ?: pseudo

/**
 * Dernière activité de chaque ami (clé = id de l'ami) : son souvenir le plus récemment créé.
 * Un pin dont la date est illisible est ignoré.
 */
internal fun dernieresActivites(pins: List<PinDto>): Map<Long, ActiviteAmi> =
    pins.mapNotNull { pin -> instantEnMillis(pin.createdAt)?.let { pin to it } }
        .groupBy { (pin, _) -> pin.owner.id }
        .mapValues { (_, pinsDeLAmi) ->
            val (pin, quand) = pinsDeLAmi.maxBy { it.second }
            ActiviteAmi(
                texte = pin.title,
                quand = quand,
                photo = pin.photos.firstOrNull()?.let { it.thumbnailUrl ?: it.url },
            )
        }

/**
 * `2026-12-13T10:15:30.123456Z` (format `Instant.toString()` du back) → millisecondes depuis 1970.
 * Écrit à la main : java.time demande l'API 26 et l'app démarre à l'API 24. Accepte aussi un
 * décalage `+01:00`. `null` si la date est illisible.
 */
internal fun instantEnMillis(iso: String): Long? {
    val m = Regex("""^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})(?::(\d{2})(?:\.(\d+))?)?(Z|[+-]\d{2}:\d{2})$""")
        .matchEntire(iso.trim()) ?: return null
    val (annee, mois, jour, heure, minute) = m.destructured
    val seconde = m.groupValues[6].ifEmpty { "0" }.toInt()
    val millis = m.groupValues[7].padEnd(3, '0').take(3).toInt()
    val zone = m.groupValues[8]

    val calendrier = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(annee.toInt(), mois.toInt() - 1, jour.toInt(), heure.toInt(), minute.toInt(), seconde)
        set(Calendar.MILLISECOND, millis)
    }
    val decalage = if (zone == "Z") 0L else {
        val signe = if (zone.startsWith("-")) -1 else 1
        signe * (zone.substring(1, 3).toLong() * 60 + zone.substring(4, 6).toLong()) * 60_000
    }
    return calendrier.timeInMillis - decalage
}

internal fun ApiError.versAmisErreur(): AmisErreur = when (this) {
    ApiError.Network -> AmisErreur.Reseau
    ApiError.Unknown -> AmisErreur.Inconnue
    is ApiError.Http -> when {
        status == 401 -> AmisErreur.SessionExpiree
        status == 404 -> AmisErreur.Introuvable
        status == 429 -> AmisErreur.TropDeRequetes
        status >= 500 -> AmisErreur.Serveur
        else -> AmisErreur.Inconnue
    }
}
