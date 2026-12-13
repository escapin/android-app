package com.escapin.android.ui.screens.amis

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.escapin.android.EscapinApp
import com.escapin.android.R
import com.escapin.android.data.amis.AmisErreur
import com.escapin.android.data.amis.AmisRepository
import com.escapin.android.data.amis.AmisResultat
import com.escapin.android.data.amis.EnvoiDemandeResultat
import com.escapin.android.data.amis.RechercheResultat
import com.escapin.android.data.amis.RequeteRecherche
import com.escapin.android.data.amis.requeteRecherche
import com.escapin.android.data.model.Ami
import com.escapin.android.data.model.DemandeAmi
import com.escapin.android.data.model.enAmi
import com.escapin.android.data.model.UtilisateurTrouve
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * État de la page Amis.
 *
 * @param charge le premier chargement a abouti : la page affiche les listes (même vides).
 * @param erreurChargement le chargement a échoué : sans liste déjà affichée, la page propose « Réessayer ».
 * @param demandesEnvoyees ids des personnes à qui j'ai envoyé une demande pendant cette session.
 *   Le back n'a pas de route pour lister les demandes envoyées : après un redémarrage de l'app,
 *   la recherche les remontre avec « Ajouter » (le back répond alors « déjà envoyée »).
 * @param enCours ids pour lesquels une action est en cours (évite les doubles clics).
 */
data class AmisUiState(
    val chargement: Boolean = false,
    val charge: Boolean = false,
    val amis: List<Ami> = emptyList(),
    val demandes: List<DemandeAmi> = emptyList(),
    val erreurChargement: AmisErreur? = null,
    val recherche: EtatRecherche = EtatRecherche.Inactive,
    val demandesEnvoyees: Set<String> = emptySet(),
    val enCours: Set<String> = emptySet(),
)

sealed interface AmisEvent {
    /** Un message court à afficher (Toast), avec un pseudo éventuel à insérer dans le texte. */
    data class Message(@StringRes val texte: Int, val pseudo: String? = null) : AmisEvent

    /** Le back refuse la session (refresh impossible) : il faut se reconnecter. */
    data object SessionExpiree : AmisEvent
}

class AmisViewModel(private val repository: AmisRepository) : ViewModel() {
    private val _state = MutableStateFlow(AmisUiState())
    val state: StateFlow<AmisUiState> = _state.asStateFlow()

    private val _events = Channel<AmisEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var rechercheJob: Job? = null
    private var dernierChargement = 0L

    /**
     * Charge les amis et les demandes. À l'ouverture de la page, on ne recharge pas si la liste a
     * moins d'une minute (retour depuis le profil d'un ami) : le back limite à 60 appels / min.
     */
    fun charger(force: Boolean = true) {
        val s = _state.value
        if (s.chargement) return
        if (!force && s.charge && System.currentTimeMillis() - dernierChargement < RECHARGEMENT_MIN) return
        _state.update { it.copy(chargement = true, erreurChargement = null) }

        viewModelScope.launch {
            when (val resultat = repository.charger()) {
                is AmisResultat.Succes -> {
                    dernierChargement = System.currentTimeMillis()
                    _state.update {
                        it.copy(chargement = false, charge = true, amis = resultat.amis, demandes = resultat.demandes)
                    }
                }
                is AmisResultat.Echec -> {
                    _state.update { it.copy(chargement = false, erreurChargement = resultat.erreur) }
                    if (resultat.erreur == AmisErreur.SessionExpiree) sessionExpiree()
                    // Listes déjà affichées : on les garde et on prévient juste par un message.
                    else if (_state.value.charge) message(messageErreur(resultat.erreur))
                }
            }
        }
    }

    /** Appelé à chaque frappe dans la barre de recherche. La recherche part 350 ms après la dernière frappe. */
    fun onRechercheChange(saisie: String) {
        rechercheJob?.cancel()
        val requete = requeteRecherche(saisie)
        _state.update {
            it.copy(
                recherche = when (requete) {
                    RequeteRecherche.Vide -> EtatRecherche.Inactive
                    RequeteRecherche.TropCourte -> EtatRecherche.TropCourte
                    RequeteRecherche.Invalide -> EtatRecherche.Invalide
                    is RequeteRecherche.Valide -> EtatRecherche.Chargement(requete.texte)
                },
            )
        }
        if (requete !is RequeteRecherche.Valide) return

        rechercheJob = viewModelScope.launch {
            delay(DELAI_RECHERCHE)
            val etat = when (val resultat = repository.rechercher(requete.texte)) {
                is RechercheResultat.Succes -> EtatRecherche.Resultats(requete.texte, resultat.utilisateurs)
                is RechercheResultat.Echec -> {
                    if (resultat.erreur == AmisErreur.SessionExpiree) return@launch sessionExpiree()
                    EtatRecherche.Erreur(requete.texte, resultat.erreur)
                }
            }
            _state.update { it.copy(recherche = etat) }
        }
    }

    /** Touche « Envoyer » du clavier ou « + » de la barre : ajoute la personne qui a exactement ce pseudo. */
    fun ajouterParPseudo(pseudo: String) {
        val cle = "pseudo:${pseudo.lowercase()}"
        if (cle in _state.value.enCours) return
        val s = _state.value

        // Déjà connu : pas besoin d'appeler le back.
        s.amis.firstOrNull { it.pseudo.equals(pseudo, ignoreCase = true) }?.let {
            message(R.string.amis_already_friends, it.pseudo)
            return
        }
        s.demandes.firstOrNull { it.pseudo.equals(pseudo, ignoreCase = true) }?.let {
            accepter(it)
            return
        }
        val trouve = (s.recherche as? EtatRecherche.Resultats)?.utilisateurs
            ?.firstOrNull { it.pseudo.equals(pseudo, ignoreCase = true) }
        if (trouve != null) {
            envoyerDemande(trouve)
            return
        }

        commencer(cle)
        viewModelScope.launch {
            val (utilisateur, resultat) = repository.ajouterParPseudo(pseudo)
            terminer(cle)
            apresEnvoi(utilisateur?.id, utilisateur?.pseudo ?: pseudo, resultat)
        }
    }

    /** « + Ajouter » sur un résultat de recherche. */
    fun envoyerDemande(utilisateur: UtilisateurTrouve) {
        if (utilisateur.id in _state.value.enCours) return
        commencer(utilisateur.id)
        viewModelScope.launch {
            val resultat = repository.envoyerDemande(utilisateur.id)
            terminer(utilisateur.id)
            apresEnvoi(utilisateur.id, utilisateur.pseudo, resultat)
        }
    }

    private suspend fun apresEnvoi(id: String?, pseudo: String, resultat: EnvoiDemandeResultat) {
        when (resultat) {
            EnvoiDemandeResultat.Envoyee -> {
                if (id != null) _state.update { it.copy(demandesEnvoyees = it.demandesEnvoyees + id) }
                message(R.string.amis_request_sent, pseudo)
            }
            EnvoiDemandeResultat.DejaEnvoyee -> {
                if (id != null) _state.update { it.copy(demandesEnvoyees = it.demandesEnvoyees + id) }
                message(R.string.amis_request_already_sent, pseudo)
            }
            EnvoiDemandeResultat.DevenusAmis -> {
                message(R.string.amis_now_friends, pseudo)
                charger()
            }
            EnvoiDemandeResultat.DejaAmis -> {
                message(R.string.amis_already_friends, pseudo)
                charger()
            }
            EnvoiDemandeResultat.PseudoInconnu -> message(R.string.amis_error_unknown_pseudo, pseudo)
            is EnvoiDemandeResultat.Echec -> echecAction(resultat.erreur)
        }
    }

    fun accepter(demande: DemandeAmi) = action(demande.id, appel = { repository.accepter(demande.id) }) {
        it.copy(
            demandes = it.demandes.filterNot { d -> d.id == demande.id },
            amis = it.amis.filterNot { a -> a.id == demande.id } + demande.enAmi(),
        )
    }

    fun refuser(demande: DemandeAmi) = action(demande.id, appel = { repository.refuser(demande.id) }) {
        it.copy(demandes = it.demandes.filterNot { d -> d.id == demande.id })
    }

    fun retirer(ami: Ami) = action(ami.id, appel = { repository.retirer(ami.id) }) {
        it.copy(amis = it.amis.filterNot { a -> a.id == ami.id }, demandesEnvoyees = it.demandesEnvoyees - ami.id)
    }

    /**
     * Appelle le back puis, si c'est bon, met la liste à jour sans tout recharger. Si la demande
     * ou l'ami n'existe plus (404 : déjà traité ailleurs), on recharge pour afficher la vraie liste.
     */
    private fun action(id: String, appel: suspend () -> AmisErreur?, appliquer: (AmisUiState) -> AmisUiState) {
        if (id in _state.value.enCours) return
        commencer(id)
        viewModelScope.launch {
            val erreur = appel()
            terminer(id)
            when (erreur) {
                null -> _state.update(appliquer)
                AmisErreur.Introuvable -> {
                    message(R.string.amis_error_gone)
                    charger()
                }
                else -> echecAction(erreur)
            }
        }
    }

    private suspend fun echecAction(erreur: AmisErreur) {
        if (erreur == AmisErreur.SessionExpiree) sessionExpiree() else message(messageErreur(erreur))
    }

    private fun commencer(id: String) = _state.update { it.copy(enCours = it.enCours + id) }

    private fun terminer(id: String) = _state.update { it.copy(enCours = it.enCours - id) }

    private fun message(@StringRes texte: Int, pseudo: String? = null) {
        _events.trySend(AmisEvent.Message(texte, pseudo))
    }

    /** Oublie les listes (un autre compte peut se connecter ensuite) et prévient l'écran. */
    private suspend fun sessionExpiree() {
        _state.value = AmisUiState()
        _events.send(AmisEvent.SessionExpiree)
    }

    companion object {
        private const val DELAI_RECHERCHE = 350L
        private const val RECHARGEMENT_MIN = 60_000L

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as EscapinApp
                AmisViewModel(app.amisRepository)
            }
        }
    }
}

/** Message de chaque erreur, partagé par la page Amis et le profil d'un ami. */
@StringRes
internal fun messageErreur(erreur: AmisErreur): Int = when (erreur) {
    AmisErreur.Reseau -> R.string.profil_error_network
    AmisErreur.Serveur -> R.string.profil_error_server
    AmisErreur.TropDeRequetes -> R.string.amis_error_rate_limited
    AmisErreur.SessionExpiree -> R.string.profil_error_session_expired
    AmisErreur.Introuvable -> R.string.amis_error_gone
    AmisErreur.Inconnue -> R.string.profil_error_unknown
}
