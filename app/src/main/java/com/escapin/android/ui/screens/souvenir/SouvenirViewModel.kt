package com.escapin.android.ui.screens.souvenir

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.escapin.android.EscapinApp
import com.escapin.android.data.model.Souvenir
import com.escapin.android.data.souvenir.SouvenirErreur
import com.escapin.android.data.souvenir.SouvenirRepository
import com.escapin.android.data.souvenir.SouvenirResultat
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * État de la page Souvenir.
 *
 * @param souvenir `null` tant que le premier chargement n'a pas abouti.
 * @param aucunSouvenir l'utilisateur n'a encore aucun souvenir : la page affiche un état vide.
 * @param erreurChargement le chargement a échoué : la page propose « Réessayer ».
 */
data class SouvenirUiState(
    val chargement: Boolean = false,
    val souvenir: Souvenir? = null,
    val aucunSouvenir: Boolean = false,
    val erreurChargement: SouvenirErreur? = null,
)

sealed interface SouvenirEvent {
    /** Le back refuse la session (refresh impossible) : il faut se reconnecter. */
    data object SessionExpiree : SouvenirEvent
}

class SouvenirViewModel(private val repository: SouvenirRepository) : ViewModel() {
    private val _state = MutableStateFlow(SouvenirUiState())
    val state: StateFlow<SouvenirUiState> = _state.asStateFlow()

    private val _events = Channel<SouvenirEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /**
     * Charge le souvenir [id] (`null` = le plus récent). Appelé à l'ouverture de la page, qui
     * rafraîchit aussi les URL des photos (valables 1 h), et par « Réessayer ».
     */
    fun charger(id: String?) {
        if (_state.value.chargement) return
        _state.update { it.copy(chargement = true, erreurChargement = null) }

        viewModelScope.launch {
            when (val resultat = repository.charger(id)) {
                is SouvenirResultat.Succes -> _state.update {
                    it.copy(chargement = false, souvenir = resultat.souvenir, aucunSouvenir = false)
                }
                SouvenirResultat.Aucun -> _state.update {
                    it.copy(chargement = false, souvenir = null, aucunSouvenir = true)
                }
                is SouvenirResultat.Echec -> {
                    _state.update { it.copy(chargement = false, erreurChargement = resultat.erreur) }
                    if (resultat.erreur == SouvenirErreur.SessionExpiree) sessionExpiree()
                }
            }
        }
    }

    /** Oublie le souvenir (un autre compte peut se connecter ensuite) et prévient l'écran. */
    private suspend fun sessionExpiree() {
        _state.value = SouvenirUiState()
        _events.send(SouvenirEvent.SessionExpiree)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as EscapinApp
                SouvenirViewModel(app.souvenirRepository)
            }
        }
    }
}
