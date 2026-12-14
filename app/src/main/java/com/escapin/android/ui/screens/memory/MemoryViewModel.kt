package com.escapin.android.ui.screens.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.escapin.android.EscapinApp
import com.escapin.android.data.memory.MemoryError
import com.escapin.android.data.memory.MemoryRepository
import com.escapin.android.data.memory.MemoryResult
import com.escapin.android.data.model.Memory
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** State and logic of the memory page */

/** Memory page state, memory is null until the first load ends */
data class MemoryUiState(
    val loading: Boolean = false,
    val memory: Memory? = null,
    val noMemory: Boolean = false,
    val loadError: MemoryError? = null,
)

sealed interface MemoryEvent {
    /** The backend refuses the session, the user must sign in again */
    data object SessionExpired : MemoryEvent
}

class MemoryViewModel(private val repository: MemoryRepository) : ViewModel() {
    private val _state = MutableStateFlow(MemoryUiState())
    val state: StateFlow<MemoryUiState> = _state.asStateFlow()

    private val _events = Channel<MemoryEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /** Loads memory [id] or the latest one, on open to refresh photo URLs and on retry */
    fun load(id: String?) {
        if (_state.value.loading) return
        _state.update { it.copy(loading = true, loadError = null) }

        viewModelScope.launch {
            when (val result = repository.load(id)) {
                is MemoryResult.Success -> _state.update {
                    it.copy(loading = false, memory = result.memory, noMemory = false)
                }
                MemoryResult.None -> _state.update {
                    it.copy(loading = false, memory = null, noMemory = true)
                }
                is MemoryResult.Failed -> {
                    _state.update { it.copy(loading = false, loadError = result.error) }
                    if (result.error == MemoryError.SessionExpired) sessionExpired()
                }
            }
        }
    }

    /** Clears the memory so another account never sees it, then tells the screen */
    private suspend fun sessionExpired() {
        _state.value = MemoryUiState()
        _events.send(MemoryEvent.SessionExpired)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as EscapinApp
                MemoryViewModel(app.memoryRepository)
            }
        }
    }
}
