package com.jarvis.core.engine

/**
 * Internal execution state machine of the JarvisEngine.
 */
sealed class EngineState {
    object Idle : EngineState()
    object Listening : EngineState()
    object Transcribing : EngineState()
    object Thinking : EngineState()
    data class ExecutingTool(val toolName: String) : EngineState()
    data class ProcessingToolResult(val toolName: String) : EngineState()
    data class Responding(val text: String) : EngineState()
    object Speaking : EngineState()
    data class Error(val message: String) : EngineState()
}

/**
 * Simplified UI-observable state representation.
 */
sealed class UiEngineState {
    object Idle : UiEngineState()
    object Listening : UiEngineState()
    data class Processing(val currentStep: String) : UiEngineState()
    object Speaking : UiEngineState()
    data class Error(val message: String) : UiEngineState()
}

fun EngineState.toUiState(): UiEngineState {
    return when (this) {
        is EngineState.Idle -> UiEngineState.Idle
        is EngineState.Listening -> UiEngineState.Listening
        is EngineState.Transcribing -> UiEngineState.Processing("Transcribing Speech...")
        is EngineState.Thinking -> UiEngineState.Processing("Reasoning...")
        is EngineState.ExecutingTool -> UiEngineState.Processing("Executing $toolName...")
        is EngineState.ProcessingToolResult -> UiEngineState.Processing("Processing $toolName result...")
        is EngineState.Responding -> UiEngineState.Processing("Formatting response...")
        is EngineState.Speaking -> UiEngineState.Speaking
        is EngineState.Error -> UiEngineState.Error(message)
    }
}
