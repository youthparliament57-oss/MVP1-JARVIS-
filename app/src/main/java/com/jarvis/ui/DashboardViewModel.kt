package com.jarvis.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jarvis.core.engine.EngineState
import com.jarvis.core.engine.JarvisEngine
import com.jarvis.core.engine.UiEngineState
import com.jarvis.core.engine.toUiState
import com.jarvis.core.model.SessionMessage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel managing UI state and interaction for J.A.R.V.I.S. Dashboard.
 */
class DashboardViewModel(
    private val jarvisEngine: JarvisEngine
) : ViewModel() {

    val uiEngineState: StateFlow<UiEngineState> = jarvisEngine.engineState
        .map { it.toUiState() }
        .stateIn(viewModelScope, SharingStarted.Lazily, UiEngineState.Idle)

    val rawEngineState: StateFlow<EngineState> = jarvisEngine.engineState

    val conversationHistory: StateFlow<List<SessionMessage>> = jarvisEngine.history

    fun sendTextMessage(input: String) {
        if (input.isBlank()) return
        viewModelScope.launch {
            jarvisEngine.processTextInput(input, speakOutput = true)
        }
    }

    fun startVoiceInput() {
        viewModelScope.launch {
            jarvisEngine.processVoiceInput(speakOutput = true)
        }
    }

    fun clearSession() {
        jarvisEngine.clearSession()
    }
}
