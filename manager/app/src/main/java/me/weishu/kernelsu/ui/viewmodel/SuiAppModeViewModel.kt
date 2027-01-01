package me.weishu.kernelsu.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.weishu.kernelsu.data.model.SuiMode
import me.weishu.kernelsu.data.repository.SettingsRepository
import me.weishu.kernelsu.data.repository.SettingsRepositoryImpl

data class SuiAppModeUiState(
    /** Null until Sui answers the manager, so nothing is offered that could not be applied. */
    val mode: SuiMode? = null,
    val busy: Boolean = false,
    val writeFailed: Boolean = false,
)

/** The Sui permission of one uid, for the app profile page. */
class SuiAppModeViewModel(
    private val uid: Int,
    private val repo: SettingsRepository = SettingsRepositoryImpl(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(SuiAppModeUiState())
    val uiState: StateFlow<SuiAppModeUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    fun load() {
        if (_uiState.value.busy) return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val mode = repo.suiAppMode(uid).getOrNull()?.let(SuiMode::of)
            _uiState.update { it.copy(mode = mode) }
        }
    }

    fun setMode(mode: SuiMode) {
        val state = _uiState.value
        if (state.mode == null || state.busy || state.mode == mode) return
        // A read that started earlier must not put the old permission back.
        loadJob?.cancel()
        _uiState.update { it.copy(busy = true) }
        viewModelScope.launch {
            val written = repo.setSuiAppMode(uid, mode.flags).isSuccess
            _uiState.update {
                if (written) it.copy(mode = mode, busy = false) else it.copy(busy = false, writeFailed = true)
            }
            if (!written) load()
        }
    }

    fun consumeWriteFailure() {
        _uiState.update { it.copy(writeFailed = false) }
    }
}
