package com.escapin.android.ui.screens.profil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.escapin.android.EscapinApp
import com.escapin.android.data.model.Profil
import com.escapin.android.data.profil.ProfilErreur
import com.escapin.android.data.profil.ProfilRepository
import com.escapin.android.data.profil.ProfilResultat
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * État de la page Profil.
 *
 * @param profil `null` tant que le premier chargement n'a pas abouti.
 * @param erreurChargement le chargement a échoué : la page propose « Réessayer ».
 * @param erreurEnregistrement affichée sur la page « Modifier le profil », qui reste ouverte.
 */
data class ProfilUiState(
    val chargement: Boolean = false,
    val profil: Profil? = null,
    val erreurChargement: ProfilErreur? = null,
    val enregistrement: Boolean = false,
    val erreurEnregistrement: ProfilErreur? = null,
)

sealed interface ProfilEvent {
    /** Les modifications sont enregistrées : on revient sur la page Profil. */
    data object Enregistre : ProfilEvent

    /** Le back refuse la session (refresh impossible) : il faut se reconnecter. */
    data object SessionExpiree : ProfilEvent
}

class ProfilViewModel(private val repository: ProfilRepository) : ViewModel() {
    private val _state = MutableStateFlow(ProfilUiState())
    val state: StateFlow<ProfilUiState> = _state.asStateFlow()

    private val _events = Channel<ProfilEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /** `GET /users/me`. Appelé à l'ouverture de la page (qui rafraîchit aussi les URL d'images, valables 1 h) et par « Réessayer ». */
    fun charger() {
        if (_state.value.chargement) return
        _state.update { it.copy(chargement = true, erreurChargement = null) }

        viewModelScope.launch {
            when (val resultat = repository.charger()) {
                is ProfilResultat.Succes -> _state.update { it.copy(chargement = false, profil = resultat.profil) }
                is ProfilResultat.Echec -> {
                    _state.update { it.copy(chargement = false, erreurChargement = resultat.erreur) }
                    if (resultat.erreur == ProfilErreur.SessionExpiree) sessionExpiree()
                }
            }
        }
    }

    fun enregistrer(modifie: Profil) {
        val actuel = _state.value.profil ?: return
        if (_state.value.enregistrement) return
        _state.update { it.copy(enregistrement = true, erreurEnregistrement = null) }

        viewModelScope.launch {
            when (val resultat = repository.enregistrer(avant = actuel, apres = modifie)) {
                is ProfilResultat.Succes -> {
                    _state.update { it.copy(enregistrement = false, profil = resultat.profil) }
                    _events.send(ProfilEvent.Enregistre)
                }
                is ProfilResultat.Echec -> {
                    _state.update { it.copy(enregistrement = false, erreurEnregistrement = resultat.erreur) }
                    if (resultat.erreur == ProfilErreur.SessionExpiree) sessionExpiree()
                }
            }
        }
    }

    /** Oublie le profil (un autre compte peut se connecter ensuite) et prévient l'écran. */
    private suspend fun sessionExpiree() {
        _state.value = ProfilUiState()
        _events.send(ProfilEvent.SessionExpiree)
    }

    fun effacerErreurEnregistrement() {
        _state.update { it.copy(erreurEnregistrement = null) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as EscapinApp
                ProfilViewModel(app.profilRepository)
            }
        }
    }
}
