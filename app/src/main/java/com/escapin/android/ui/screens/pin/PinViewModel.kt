package com.escapin.android.ui.screens.pin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.escapin.android.EscapinApp
import com.escapin.android.data.map.MapPin
import com.escapin.android.data.pin.CreatePinOutcome
import com.escapin.android.data.pin.LoadPinsOutcome
import com.escapin.android.data.pin.NewPin
import com.escapin.android.data.pin.PinError
import com.escapin.android.data.pin.PinRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** State and logic for loading map pins and saving a new pin */

data class PinUiState(
    val pins: List<MapPin> = emptyList(),
    val saving: Boolean = false,
    val saveError: PinError? = null,
)

sealed interface PinEvent {
    data object Created : PinEvent
    data object SessionExpired : PinEvent
    data class LoadFailed(val error: PinError) : PinEvent
}

class PinViewModel(private val repository: PinRepository) : ViewModel() {
    private val _state = MutableStateFlow(PinUiState())
    val state: StateFlow<PinUiState> = _state.asStateFlow()

    private val _events = Channel<PinEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var loadJob: Job? = null
    private var saveJob: Job? = null

    fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            // Pins of the last connection right away, so the map is not empty while loading or offline
            if (_state.value.pins.isEmpty()) {
                val cached = repository.cachedPins()
                if (cached.isNotEmpty()) _state.update { it.copy(pins = cached) }
            }

            when (val outcome = repository.loadPins()) {
                is LoadPinsOutcome.Success -> _state.update { it.copy(pins = outcome.pins) }
                is LoadPinsOutcome.Failure -> when {
                    outcome.error == PinError.SessionExpired -> _events.send(PinEvent.SessionExpired)
                    // Offline with saved pins shown: the offline banner already says it
                    outcome.error == PinError.Network && _state.value.pins.isNotEmpty() -> Unit
                    else -> _events.send(PinEvent.LoadFailed(outcome.error))
                }
            }
        }
    }

    fun create(pin: NewPin) {
        if (_state.value.saving) return
        loadJob?.cancel() // An older list must not overwrite the new pin
        _state.update { it.copy(saving = true, saveError = null) }

        saveJob = viewModelScope.launch {
            when (val outcome = repository.createPin(pin)) {
                is CreatePinOutcome.Success -> {
                    _state.update { it.copy(saving = false, pins = listOf(outcome.pin) + it.pins) }
                    _events.send(PinEvent.Created)
                }

                is CreatePinOutcome.Failure -> {
                    _state.update { it.copy(saving = false, saveError = outcome.error) }
                    if (outcome.error == PinError.SessionExpired) _events.send(PinEvent.SessionExpired)
                }
            }
        }
    }

    fun clearSaveError() {
        _state.update { it.copy(saveError = null) }
    }

    /** Clears all state so another account never sees these pins */
    fun reset() {
        loadJob?.cancel()
        saveJob?.cancel()
        _state.value = PinUiState()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as EscapinApp
                PinViewModel(app.pinRepository)
            }
        }
    }
}
