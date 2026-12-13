package com.escapin.android.ui.screens.amis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.escapin.android.EscapinApp
import com.escapin.android.data.amis.AmisErreur
import com.escapin.android.data.amis.AmisRepository
import com.escapin.android.data.amis.ProfilPublicResultat
import com.escapin.android.data.model.ProfilPublic
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * État du profil d'un ami.
 *
 * @param profil d'abord l'aperçu tiré de la liste d'amis (prénom, avatar) s'il existe, puis le
 *   profil complet du back. `null` tant que rien n'est connu.
 * @param complet le profil vient de `GET /users/{pseudo}` (bannière et nom compris).
 * @param erreur le chargement a échoué. Si [profil] est l'aperçu, la page l'affiche quand même.
 */
data class AmiProfilUiState(
    val chargement: Boolean = false,
    val profil: ProfilPublic? = null,
    val complet: Boolean = false,
    val erreur: AmisErreur? = null,
)

sealed interface AmiProfilEvent {
    /** Le back refuse la session (refresh impossible) : il faut se reconnecter. */
    data object SessionExpiree : AmiProfilEvent
}

class AmiProfilViewModel(
    private val repository: AmisRepository,
    private val pseudo: String,
) : ViewModel() {
    private val _state = MutableStateFlow(AmiProfilUiState(profil = repository.apercu(pseudo)))
    val state: StateFlow<AmiProfilUiState> = _state.asStateFlow()

    private val _events = Channel<AmiProfilEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /** `GET /users/{pseudo}` (gardé 30 min en mémoire). Appelé à l'ouverture et par « Réessayer ». */
    fun charger() {
        if (_state.value.chargement || _state.value.complet) return
        _state.update { it.copy(chargement = true, erreur = null) }

        viewModelScope.launch {
            when (val resultat = repository.profilPublic(pseudo)) {
                is ProfilPublicResultat.Succes -> _state.update {
                    it.copy(chargement = false, profil = resultat.profil, complet = true)
                }
                is ProfilPublicResultat.Echec -> {
                    _state.update { it.copy(chargement = false, erreur = resultat.erreur) }
                    if (resultat.erreur == AmisErreur.SessionExpiree) {
                        _state.value = AmiProfilUiState()
                        _events.send(AmiProfilEvent.SessionExpiree)
                    }
                }
            }
        }
    }

    companion object {
        /** Un ViewModel par pseudo : à utiliser avec `viewModel(key = pseudo, factory = …)`. */
        fun factory(pseudo: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as EscapinApp
                AmiProfilViewModel(app.amisRepository, pseudo)
            }
        }
    }
}
